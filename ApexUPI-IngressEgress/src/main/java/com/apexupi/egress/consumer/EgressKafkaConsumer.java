package com.apexupi.egress.consumer;

import com.apexupi.demo.DemoMetricsService;
import com.apexupi.egress.model.PaymentResult;
import com.apexupi.egress.service.WebhookService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EgressKafkaConsumer {

    private final ObjectMapper objectMapper;
    private final WebhookService webhookService;
    private final DemoMetricsService demoMetricsService;

    @KafkaListener(topics = "payment-results", groupId = "egress-group")
    public void consume(String message, Acknowledgment acknowledgment) {
        try {
            PaymentResult result = objectMapper.readValue(message, PaymentResult.class);
            log.info("[EGRESS] Result received from queue: {}", result.getTxnId());

            webhookService.sendWebhook(result.getWebhookUrl(), result);

            demoMetricsService.incrementWebhooksDelivered();
            demoMetricsService.markWebhookDelivered(result.getTxnId());
            log.info("[EGRESS] Webhook sent to GPay Backend: {}", result.getTxnId());

            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Failed to process egress message", e);
        }
    }
}
