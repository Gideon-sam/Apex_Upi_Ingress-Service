package com.apexupi.ingress.controller;

import com.apexupi.demo.DemoMetricsService;
import com.apexupi.ingress.model.PaymentRequest;
import com.apexupi.ingress.model.PaymentResponse;
import com.apexupi.ingress.service.IdempotencyService;
import com.apexupi.ingress.service.IngressKafkaPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class IngressController {

    private final IdempotencyService idempotencyService;
    private final IngressKafkaPublisher kafkaPublisher;
    private final DemoMetricsService demoMetricsService;

    @PostMapping("/payment")
    public ResponseEntity<PaymentResponse> processPayment(@RequestBody PaymentRequest request) {
        demoMetricsService.incrementTotalReceived();
        log.info("[INGRESS] Reqpay received: {} from {}", request.getTxnId(), request.getPayerVpa());

        boolean isNew = idempotencyService.checkAndSet(request.getTxnId());

        if (!isNew) {
            int attempts = idempotencyService.getAttempts(request.getTxnId());
            PaymentResponse response = PaymentResponse.builder()
                    .status("REJECTED")
                    .txnId(request.getTxnId())
                    .message("Duplicate Reqpay blocked by idempotency check")
                    .reason("IDEMPOTENCY_CHECK_FAILED")
                    .attemptNumber(attempts)
                    .rejectedAt(Instant.now().toString())
                    .build();
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        kafkaPublisher.publish("payment-requests", request);
        demoMetricsService.incrementTotalAccepted();
        demoMetricsService.initTransaction(request.getTxnId());
        demoMetricsService.updateIngressStatus(request.getTxnId(), "ACCEPTED");

        PaymentResponse response = PaymentResponse.builder()
                .status("ACCEPTED")
                .txnId(request.getTxnId())
                .message("Reqpay accepted and queued")
                .queuedAt(Instant.now().toString())
                .note("Final result will be delivered via webhook")
                .build();
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @PostMapping("/payment-no-check")
    public ResponseEntity<PaymentResponse> processPaymentNoCheck(@RequestBody PaymentRequest request) {
        demoMetricsService.incrementTotalReceived();
        demoMetricsService.incrementNoCheckEntries();
        log.info("[INGRESS] Reqpay received: {} from {}", request.getTxnId(), request.getPayerVpa());

        kafkaPublisher.publish("payment-requests-no-check", request);

        PaymentResponse response = PaymentResponse.builder()
                .status("ACCEPTED")
                .txnId(request.getTxnId())
                .message("Reqpay accepted and queued without idempotency check")
                .queuedAt(Instant.now().toString())
                .note("Final result will be delivered via webhook")
                .build();
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/payment/status/{txn_id}")
    public ResponseEntity<Object> getPaymentStatus(@PathVariable("txn_id") String txnId) {
        String status = idempotencyService.getStatus(txnId);
        if (status == null) {
            return ResponseEntity.ok().body(new Object() {
                public String txn_id = txnId;
                public String current_state = "NOT_FOUND";
                public String message = "No record in Redis";
            });
        } else {
            return ResponseEntity.ok().body(new Object() {
                public String txn_id = txnId;
                public String current_state = status;
                public String first_seen_at = idempotencyService.getFirstSeenTime(txnId);
                public int duplicate_attempts = idempotencyService.getAttempts(txnId) - 1; // 1 means no duplicate
                public String redis_key = "TXN:" + txnId;
            });
        }
    }
}
