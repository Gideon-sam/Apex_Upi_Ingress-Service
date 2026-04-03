package com.apexupi.ingress.controller;

import com.apexupi.ingress.service.MetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/demo")
@RequiredArgsConstructor
public class DemoController {

    private final MetricsService metricsService;

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary() {
        Map<String, Object> summary = new java.util.LinkedHashMap<>();
        summary.put("timestamp", LocalDateTime.now().toString());
        summary.put("cbs_status", MockCBSController.cbsDown ? "DOWN" : "UP");
        summary.put("total_requests_received", metricsService.getTotalReceived());
        summary.put("total_idempotent_accepted", metricsService.getTotalAcceptedQueue());
        summary.put("total_duplicates_rejected", metricsService.getTotalRejectedDuplicates());
        summary.put("total_successfully_processed", metricsService.getTotalProcessedSuccess());
        summary.put("queue_backlog",
                Math.max(0, metricsService.getTotalAcceptedQueue() - metricsService.getTotalProcessedSuccess()));
        return ResponseEntity.ok(summary);
    }

    @PostMapping("/reset")
    public ResponseEntity<String> resetMetrics() {
        metricsService.reset();
        return ResponseEntity.ok("Metrics wiped clean. Ready for new JMeter test.");
    }
}
