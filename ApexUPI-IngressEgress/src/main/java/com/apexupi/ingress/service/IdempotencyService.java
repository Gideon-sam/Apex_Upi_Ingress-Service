package com.apexupi.ingress.service;

import com.apexupi.demo.DemoMetricsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final RedisTemplate<String, String> redisTemplate;
    private final DemoMetricsService demoMetricsService;
    private static final Duration TTL = Duration.ofDays(1);

    public boolean checkAndSet(String txnId) {
        String key = "TXN:" + txnId;
        String attemptKey = "TXN:" + txnId + ":attempts";

        Boolean isNew = redisTemplate.opsForValue().setIfAbsent(key, "QUEUED", TTL);

        if (Boolean.TRUE.equals(isNew)) {
            // New transaction
            redisTemplate.opsForValue().set(key + ":time", Instant.now().toString(), TTL);
            redisTemplate.opsForValue().set(attemptKey, "1", TTL);
            demoMetricsService.incrementRedisKeysStored();
            log.info("[REDIS] NEW Reqpay stored: TXN:{} = QUEUED", txnId);
            return true;
        } else {
            // Duplicate transaction
            Long attempts = redisTemplate.opsForValue().increment(attemptKey);
            demoMetricsService.recordDuplicateAttempt();
            demoMetricsService.incrementTotalRejectedDuplicates();
            log.info("[REDIS] DUPLICATE blocked: {} attempt #{}", txnId, attempts);
            return false;
        }
    }

    public int getAttempts(String txnId) {
        String attemptKey = "TXN:" + txnId + ":attempts";
        String val = redisTemplate.opsForValue().get(attemptKey);
        return val != null ? Integer.parseInt(val) : 0;
    }

    public String getStatus(String txnId) {
        return redisTemplate.opsForValue().get("TXN:" + txnId);
    }

    public String getFirstSeenTime(String txnId) {
        return redisTemplate.opsForValue().get("TXN:" + txnId + ":time");
    }
}
