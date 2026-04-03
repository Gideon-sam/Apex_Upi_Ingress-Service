package com.apexupi.mock;

import com.apexupi.egress.model.PaymentResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@RestController
@RequestMapping("/mock/gpay")
public class MockGPayBackendController {

    private final Map<String, PaymentResult> resultsMap = new ConcurrentHashMap<>();

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, Object>> receiveWebhook(@RequestBody PaymentResult result) {
        log.info("[GPAY-BACKEND] Webhook received: {} status={}", result.getTxnId(), result.getStatus());
        resultsMap.put(result.getTxnId(), result);

        return ResponseEntity.ok(Map.of(
                "received", true,
                "txn_id", result.getTxnId()));
    }

    @GetMapping("/results")
    public ResponseEntity<List<PaymentResult>> getAllResults() {
        return ResponseEntity.ok(new ArrayList<>(resultsMap.values()));
    }

    @GetMapping("/results/{txn_id}")
    public ResponseEntity<PaymentResult> getResultById(@PathVariable("txn_id") String txnId) {
        PaymentResult result = resultsMap.get(txnId);
        if (result != null) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.notFound().build();
    }
}
