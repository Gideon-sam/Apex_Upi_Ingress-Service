package com.apexupi.egress.service;

import com.apexupi.egress.model.PaymentResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookService {

    private final RestTemplate restTemplate;

    public void sendWebhook(String webhookUrl, PaymentResult result) {
        try {
            restTemplate.postForObject(webhookUrl, result, String.class);
            log.info("[WEBHOOK] Posted to {}: {} status={}", webhookUrl, result.getTxnId(), result.getStatus());
        } catch (Exception e) {
            log.error("[WEBHOOK] Failed to post to {}: {}", webhookUrl, e.getMessage());
        }
    }
}
