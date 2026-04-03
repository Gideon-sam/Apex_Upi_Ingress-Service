package com.apexupi.mock;

import com.apexupi.demo.DemoMetricsService;
import com.apexupi.egress.model.PaymentResult;
import com.apexupi.ingress.model.PaymentRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class MockNPCIController {

    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final RedisTemplate<String, String> redisTemplate;
    private final DemoMetricsService demoMetricsService;
    private final Random random = new Random();

    @KafkaListener(topics = { "payment-requests", "payment-requests-no-check" }, groupId = "mock-switch-group")
    public void consumeReqpay(String message, Acknowledgment acknowledgment) {
        try {
            PaymentRequest request = objectMapper.readValue(message, PaymentRequest.class);
            String txnId = request.getTxnId();

            log.info("[MOCK-SWITCH] Picked Reqpay from queue: {}", txnId);
            demoMetricsService.updateProcessingStatus(txnId, "PROCESSING");

            if (MockCBSController.cbsDown) {
                log.info("[CBS-DOWN] Cannot process {} — staying in queue", txnId);
                Thread.sleep(2000);
                return;
            }

            log.info("[MOCK-SWITCH] Routing to NPCI: {}", txnId);
            Thread.sleep(500); // Simulate NPCI processing

            String key = "TXN:" + txnId;
            redisTemplate.opsForValue().set(key, "COMPLETED");
            log.info("[REDIS] Updated {}:COMPLETED", key);
            demoMetricsService.updateProcessingStatus(txnId, "COMPLETED");

            PaymentResult result = PaymentResult.builder()
                    .txnId(txnId)
                    .status("SUCCESS")
                    .debitStatus("COMPLETED")
                    .creditStatus("COMPLETED")
                    .rrn("RRN" + (100000000000L + (long) (random.nextDouble() * 900000000000L)))
                    .processedAt(Instant.now().toString())
                    .webhookUrl(request.getWebhookUrl() != null ? request.getWebhookUrl()
                            : "http://localhost:8080/mock/gpay/webhook")
                    .build();

            String payload = objectMapper.writeValueAsString(result);
            kafkaTemplate.send("payment-results", txnId, payload);
            log.info("[MOCK-NPCI] Result published to receive-queue: {}", txnId);

            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Error in Mock Switch", e);
        }
    }
}
