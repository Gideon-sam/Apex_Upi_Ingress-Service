package com.apexupi.ingress.service;

import com.apexupi.ingress.model.PaymentRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngressKafkaPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publish(String topic, PaymentRequest request) {
        try {
            String payload = objectMapper.writeValueAsString(request);
            kafkaTemplate.send(topic, request.getTxnId(), payload);
            if (topic.equals("payment-requests")) {
                log.info("[KAFKA→SEND-QUEUE] Reqpay published: {}", request.getTxnId());
            } else {
                log.info("[NO-CHECK] Redis bypassed — published: {}", request.getTxnId());
            }
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize request", e);
        }
    }
}
