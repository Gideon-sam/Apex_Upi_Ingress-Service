package com.apexupi.demo;

import com.apexupi.mock.MockCBSController;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/demo")
@RequiredArgsConstructor
public class DemoController {

    private final DemoMetricsService demoMetricsService;

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary() {
        Map<String, Object> demoSummary = Map.of(
                "total_received", demoMetricsService.getTotalReceived(),
                "total_accepted",
                demoMetricsService.getTotalAccepted() + demoMetricsService.getWithoutRedisKafkaEntries(),
                "total_rejected_duplicates", demoMetricsService.getTotalRejectedDuplicates(),
                "kafka_send_queue", "payment-requests",
                "kafka_receive_queue", "payment-results",
                "cbs_status", MockCBSController.cbsDown ? "DOWN" : "UP",
                "redis_keys_stored", demoMetricsService.getRedisKeysStored(),
                "webhooks_delivered", demoMetricsService.getWebhooksDelivered(),
                "duplicate_attempts_blocked", demoMetricsService.getDuplicateAttemptsBlocked());

        Map<String, Object> proof = Map.of(
                "with_redis_kafka_entries", demoMetricsService.getWithRedisKafkaEntries(),
                "without_redis_kafka_entries", demoMetricsService.getWithoutRedisKafkaEntries(),
                "difference", demoMetricsService.getDuplicateAttemptsBlocked(),
                "message", String.format("Redis blocked %d duplicate entries from entering Kafka",
                        demoMetricsService.getDuplicateAttemptsBlocked()));

        Map<String, Object> response = Map.of(
                "demo_summary", demoSummary,
                "recent_transactions", demoMetricsService.getRecentTransactions(),
                "proof", proof);

        return ResponseEntity.ok(response);
    }
}
