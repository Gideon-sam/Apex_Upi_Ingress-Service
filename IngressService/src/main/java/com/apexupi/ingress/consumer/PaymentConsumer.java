package com.apexupi.ingress.consumer;

import com.apexupi.ingress.controller.MockCBSController;
import com.apexupi.ingress.service.MetricsService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@KafkaListener(topics = { "payment-requests",
        "payment-requests-no-check" }, groupId = "ingress-group", containerFactory = "kafkaListenerContainerFactory")
public class PaymentConsumer {

    private final ObjectMapper objectMapper;
    private final MetricsService metricsService;

    @KafkaHandler
    public void consume(String message, Acknowledgment acknowledgment) {
        try {
            JsonNode root = objectMapper.readTree(message);
            String txnId = root.path("txn_id").asText();

            log.info("[CONSUMER] Picked up: {}", txnId);

            if (MockCBSController.cbsDown) {
                log.info("[CBS-DOWN] Cannot process {} — message stays in queue", txnId);
                while (MockCBSController.cbsDown) {
                    Thread.sleep(1000);
                }
            }

            log.info("[CBS-UP] ✓ Payment processed successfully : {}", txnId);
            metricsService.incrementProcessed();
            acknowledgment.acknowledge();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Thread was interrupted", e);
        } catch (Exception e) {
            log.error("Failed to parse or process message", e);
        }
    }
}
