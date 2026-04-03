package com.apexupi.mock;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/mock/cbs")
public class MockCBSController {

    public static volatile boolean cbsDown = false;

    @PostMapping("/down")
    public ResponseEntity<Map<String, String>> setDown() {
        cbsDown = true;
        log.info("[CBS-MOCK] CBS is now DOWN — queue will grow");
        return ResponseEntity.ok(Map.of(
                "cbs_status", "DOWN",
                "message", "CBS failure simulated",
                "timestamp", Instant.now().toString()));
    }

    @PostMapping("/up")
    public ResponseEntity<Map<String, String>> setUp() {
        cbsDown = false;
        log.info("[CBS-MOCK] CBS is back UP — queue will drain");
        return ResponseEntity.ok(Map.of(
                "cbs_status", "UP",
                "message", "CBS recovered",
                "timestamp", Instant.now().toString()));
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, String>> getStatus() {
        return ResponseEntity.ok(Map.of(
                "cbs_status", cbsDown ? "DOWN" : "UP"));
    }
}
