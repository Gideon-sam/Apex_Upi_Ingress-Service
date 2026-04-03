package com.apexupi.ingress.service;

import com.apexupi.ingress.model.RateLimitResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final int LIMIT = 10;
    private static final long WINDOW_MILLIS = 60_000;

    private static final String LUA_SCRIPT = "local key = KEYS[1] " +
            "local now = tonumber(ARGV[1]) " +
            "local window = tonumber(ARGV[2]) " +
            "local limit = tonumber(ARGV[3]) " +
            "local clearBefore = now - window " +
            "redis.call('ZREMRANGEBYSCORE', key, 0, clearBefore) " +
            "local count = redis.call('ZCARD', key) " +
            "if count < limit then " +
            "  redis.call('ZADD', key, now, now .. '-' .. math.random(100000)) " +
            "  redis.call('PEXPIRE', key, window) " +
            "  return 1 " +
            "else " +
            "  redis.call('PEXPIRE', key, window) " +
            "  return 0 " +
            "end";

    public RateLimitResult check(String payerVpa) {
        String key = "RATELIMIT:SLIDING:" + payerVpa;

        try {
            long nowMillis = System.currentTimeMillis();

            DefaultRedisScript<Long> script = new DefaultRedisScript<>();
            script.setScriptText(LUA_SCRIPT);
            script.setResultType(Long.class);

            List<String> keys = Collections.singletonList(key);
            Long result = redisTemplate.execute(script, keys,
                    String.valueOf(nowMillis),
                    String.valueOf(WINDOW_MILLIS),
                    String.valueOf(LIMIT));

            boolean allowed = result != null && result == 1L;

            // Calculate approximate retry-after
            Long ttlMs = redisTemplate.getExpire(key);
            long retryAfterSecs = (ttlMs != null && ttlMs > 0) ? (ttlMs / 1000) + 1 : WINDOW_MILLIS / 1000;

            // Get current count for response
            Long currentCount = redisTemplate.opsForZSet().zCard(key);
            long count = currentCount != null ? currentCount : 0;

            return new RateLimitResult(allowed, count, LIMIT, retryAfterSecs);

        } catch (Exception e) {
            log.error("[REDIS-FALLBACK] Redis unreachable — skipping rate limit | vpa={} | error={}",
                    payerVpa, e.getMessage());
            return new RateLimitResult(true, 1L, LIMIT, 0L);
        }
    }
}
