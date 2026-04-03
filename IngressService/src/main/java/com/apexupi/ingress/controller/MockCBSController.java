package com.apexupi.ingress.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/mock/cbs")
public class MockCBSController {

    public static volatile boolean cbsDown = false;

    @PostMapping("/down")
    public ResponseEntity<Map<String, String>> setDown() {
        cbsDown = true;
        log.info("[CBS-DOWN] ⚠ CBS manually set to DOWN — queue will grow");
        return ResponseEntity.ok(Map.of(
                "cbs_status", "DOWN",
                "message", "CBS failure simulated",
                "timestamp", LocalDateTime.now().toString()));
    }

    @PostMapping("/up")
    public ResponseEntity<Map<String, String>> setUp() {
        cbsDown = false;
        log.info("[CBS-UP] ✓ CBS back online — queue will drain");
        return ResponseEntity.ok(Map.of(
                "cbs_status", "UP",
                "message", "CBS recovered",
                "timestamp", LocalDateTime.now().toString()));
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, String>> getStatus() {
        return ResponseEntity.ok(Map.of(
                "cbs_status", cbsDown ? "DOWN" : "UP",
                "timestamp", LocalDateTime.now().toString()));
    }
}
