package com.apexupi.ingress.controller;

import com.apexupi.ingress.exception.DuplicateTransactionException;
import com.apexupi.ingress.exception.RateLimitExceededException;
import com.apexupi.ingress.model.PaymentRequest;
import com.apexupi.ingress.model.PaymentResponse;
import com.apexupi.ingress.model.RateLimitResult;
import com.apexupi.ingress.repository.OutboxRepository;
import com.apexupi.ingress.service.IdempotencyService;
import com.apexupi.ingress.service.KafkaPublisherService;
import com.apexupi.ingress.service.MetricsService;
import com.apexupi.ingress.service.OutboxRelayService;
import com.apexupi.ingress.service.RateLimiterService;
import com.apexupi.ingress.util.RrnGenerator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final IdempotencyService idempotencyService;
    private final KafkaPublisherService kafkaPublisherService;
    private final MetricsService metricsService;
    private final RateLimiterService rateLimiterService;
    private final OutboxRepository outboxRepository;
    private final OutboxRelayService outboxRelayService;

    @PostMapping("/initiate")
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody PaymentRequest request) {
        long startNs = System.nanoTime();
        metricsService.incrementReceived();

        // Put txnId into MDC so all log lines include it
        MDC.put("txnId", request.getTxnId());

        log.info("[INGRESS] Received: {} from {} amount={}",
                request.getTxnId(), request.getPayerVpa(), request.getAmount());

        // 1. Rate Limiting Check (Redis sliding window)
        RateLimitResult rateLimitResult = rateLimiterService.check(request.getPayerVpa());
        if (!rateLimitResult.isAllowed()) {
            metricsService.incrementRejected();
            MDC.remove("txnId");
            throw new RateLimitExceededException(
                    "Rate limit exceeded for VPA " + request.getPayerVpa(),
                    rateLimitResult.getLimit(),
                    10L,
                    rateLimitResult.getRetryAfterSecs());
        }

        // 2. Two-Layer Idempotency Check (Redis → PostgreSQL fallback)
        if (idempotencyService.isDuplicate(request.getTxnId())) {
            metricsService.incrementRejected();
            int attempts = idempotencyService.incrementAndGetAttempts(request.getTxnId());
            String firstSeenAt = idempotencyService.getStatus(request.getTxnId())
                    .getOrDefault("firstSeenAt", Instant.now().toString());
            MDC.remove("txnId");
            throw new DuplicateTransactionException(
                    "Duplicate Reqpay blocked by idempotency gate",
                    request.getTxnId(),
                    firstSeenAt,
                    attempts);
        }

        // 3. Generate RRN and Mark as Seen (writes to BOTH Redis + PostgreSQL)
        String rrn = RrnGenerator.generate();
        idempotencyService.markAsSeen(request.getTxnId(), request.getWebhookUrl(), rrn);
        log.info("[REDIS] NEW — stored TXN:{} rrn={}", request.getTxnId(), rrn);

        // 4. Async Kafka Publish — returns instantly, outbox fallback handles Kafka
        // failures
        kafkaPublisherService.publish("payment-requests", request);
        metricsService.incrementAccepted();

        long processingMs = (System.nanoTime() - startNs) / 1_000_000;

        PaymentResponse response = PaymentResponse.builder()
                .status("ACCEPTED")
                .txnId(request.getTxnId())
                .rrn(rrn)
                .message("Reqpay accepted and queued for processing")
                .queuedAt(Instant.now().toString())
                .estimatedTime("async — result delivered via webhook")
                .webhookUrl(request.getWebhookUrl())
                .ingressNode("ingress-service-1")
                .processingMs(processingMs)
                .build();

        MDC.remove("txnId");
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @PostMapping("/initiate-no-check")
    public ResponseEntity<PaymentResponse> processPaymentNoCheck(@RequestBody PaymentRequest request) {
        long startNs = System.nanoTime();
        metricsService.incrementReceived();

        kafkaPublisherService.publish("payment-requests-no-check", request);
        metricsService.incrementAccepted();
        log.info("[NO-CHECK] Redis bypassed — published: {}", request.getTxnId());

        long processingMs = (System.nanoTime() - startNs) / 1_000_000;

        PaymentResponse response = PaymentResponse.builder()
                .status("ACCEPTED")
                .txnId(request.getTxnId())
                .message("Reqpay accepted and queued for processing")
                .queuedAt(Instant.now().toString())
                .estimatedTime("async")
                .webhookUrl(request.getWebhookUrl())
                .ingressNode("ingress-service-1")
                .processingMs(processingMs)
                .build();
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/status/{txn_id}")
    public ResponseEntity<Object> getPaymentStatus(@PathVariable("txn_id") String txnId) {
        if (idempotencyService.isDuplicate(txnId)) {
            Map<String, String> statusMap = idempotencyService.getStatus(txnId);
            return ResponseEntity.ok(Map.of(
                    "txn_id", txnId,
                    "status", statusMap.getOrDefault("status", "QUEUED"),
                    "rrn", statusMap.getOrDefault("rrn", "UNKNOWN"),
                    "first_seen_at", statusMap.getOrDefault("firstSeenAt", ""),
                    "webhook_url", statusMap.getOrDefault("webhookUrl", "UNKNOWN"),
                    "duplicate_attempts", Integer.parseInt(statusMap.getOrDefault("duplicateAttempts", "0")),
                    "redis_key", "TXN:" + txnId));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "txn_id", txnId,
                    "status", "NOT_FOUND",
                    "message", "No record in Redis — txnId unknown or expired"));
        }
    }

    /**
     * Outbox monitoring endpoint — shows pending/sent/dead counts.
     */
    @GetMapping("/outbox/stats")
    public ResponseEntity<Object> getOutboxStats() {
        return ResponseEntity.ok(Map.of(
                "pending", outboxRepository.countByStatus("PENDING"),
                "sent", outboxRepository.countByStatus("SENT"),
                "dead", outboxRepository.countByStatus("DEAD")));
    }

    /**
     * Rescue DEAD outbox events back to PENDING.
     * Use this during demo after Kafka recovers.
     */
    @GetMapping("/outbox/rescue")
    public ResponseEntity<Object> rescueDeadEvents() {
        int rescued = outboxRelayService.rescueDead();
        return ResponseEntity.ok(Map.of(
                "rescued", rescued,
                "message", rescued + " DEAD events restored to PENDING — relay will retry in 5s"));
    }
}
