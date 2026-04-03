package com.apexupi.ingress.service;

import com.apexupi.ingress.model.IdempotencyKey;
import com.apexupi.ingress.repository.IdempotencyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyService {

        private final RedisTemplate<String, String> redisTemplate;
        private final IdempotencyRepository idempotencyRepository;

        /**
         * Two-Layer Idempotency Check:
         * Layer 1 (Fast): Check Redis (sub-millisecond)
         * Layer 2 (Fallback): If Redis is down, check PostgreSQL
         * NEVER blindly returns false — always checks at least one source.
         */
        public boolean isDuplicate(String txnId) {
                // Layer 1: Redis (fast path)
                try {
                        Boolean exists = redisTemplate.hasKey("TXN:" + txnId);
                        if (Boolean.TRUE.equals(exists)) {
                                log.info("[IDEMPOTENCY] ✓ Duplicate caught by Redis | txnId={}", txnId);
                                return true;
                        }
                        // Redis says not found — trust it (Redis is the source of truth when healthy)
                        return false;
                } catch (Exception redisEx) {
                        log.warn("[REDIS-FALLBACK] Redis unreachable — falling back to PostgreSQL | txnId={} | error={}",
                                        txnId, redisEx.getMessage());
                }

                // Layer 2: PostgreSQL (slow but durable fallback)
                try {
                        boolean existsInDb = idempotencyRepository.existsByTxnId(txnId);
                        if (existsInDb) {
                                log.info("[IDEMPOTENCY] ✓ Duplicate caught by PostgreSQL fallback | txnId={}", txnId);
                        } else {
                                log.info("[IDEMPOTENCY] PostgreSQL confirms new txn | txnId={}", txnId);
                        }
                        return existsInDb;
                } catch (Exception dbEx) {
                        log.error("[IDEMPOTENCY] ✗ BOTH Redis AND PostgreSQL unreachable | txnId={} | error={}",
                                        txnId, dbEx.getMessage());
                        // Both layers are down — this is a catastrophic scenario.
                        // In a real PSP system, you would reject the request (return true = treat as
                        // duplicate)
                        // rather than risk a double-charge.
                        return true;
                }
        }

        /**
         * Mark transaction as seen in BOTH Redis and PostgreSQL for durability.
         */
        public void markAsSeen(String txnId, String webhookUrl, String rrn) {
                // Write to Redis (fast, volatile)
                try {
                        Duration ttl = Duration.ofSeconds(86400);
                        redisTemplate.opsForValue().set("TXN:" + txnId, "QUEUED", ttl);
                        redisTemplate.opsForValue().set("TXN:" + txnId + ":time", LocalDateTime.now().toString(), ttl);
                        if (webhookUrl != null) {
                                redisTemplate.opsForValue().set("TXN:" + txnId + ":webhook", webhookUrl, ttl);
                        }
                        if (rrn != null) {
                                redisTemplate.opsForValue().set("TXN:" + txnId + ":rrn", rrn, ttl);
                        }
                } catch (Exception e) {
                        log.error("[REDIS-FALLBACK] Cannot write to Redis | txnId={}", txnId);
                }

                // Write to PostgreSQL (slow, durable)
                try {
                        IdempotencyKey key = IdempotencyKey.builder()
                                        .txnId(txnId)
                                        .status("QUEUED")
                                        .rrn(rrn)
                                        .webhookUrl(webhookUrl)
                                        .build();
                        idempotencyRepository.save(key);
                        log.info("[IDEMPOTENCY] ✓ Saved to PostgreSQL | txnId={}", txnId);
                } catch (Exception e) {
                        log.error("[IDEMPOTENCY] ✗ PostgreSQL write failed (Redis still has it) | txnId={} | error={}",
                                        txnId, e.getMessage());
                }
        }

        public int incrementAndGetAttempts(String txnId) {
                try {
                        Long count = redisTemplate.opsForValue().increment("TXN:" + txnId + ":attempts");
                        return count != null ? count.intValue() : 1;
                } catch (Exception e) {
                        log.error("[REDIS-FALLBACK] Cannot increment attempts | txnId={}", txnId);
                        return 1;
                }
        }

        public Map<String, String> getStatus(String txnId) {
                Map<String, String> result = new HashMap<>();

                // Try Redis first
                try {
                        result.put("status", redisTemplate.opsForValue().get("TXN:" + txnId));
                        result.put("firstSeenAt", redisTemplate.opsForValue().get("TXN:" + txnId + ":time"));
                        result.put("webhookUrl", redisTemplate.opsForValue().get("TXN:" + txnId + ":webhook"));
                        result.put("rrn", redisTemplate.opsForValue().get("TXN:" + txnId + ":rrn"));
                        String attempts = redisTemplate.opsForValue().get("TXN:" + txnId + ":attempts");
                        result.put("duplicateAttempts", attempts != null ? attempts : "0");
                        if (result.get("status") != null) {
                                return result;
                        }
                } catch (Exception e) {
                        log.warn("[REDIS-FALLBACK] Cannot read status from Redis | txnId={}", txnId);
                }

                // Fallback to PostgreSQL
                try {
                        Optional<IdempotencyKey> keyOpt = idempotencyRepository.findByTxnId(txnId);
                        if (keyOpt.isPresent()) {
                                IdempotencyKey key = keyOpt.get();
                                result.put("status", key.getStatus());
                                result.put("firstSeenAt",
                                                key.getCreatedAt() != null ? key.getCreatedAt().toString() : "");
                                result.put("webhookUrl", key.getWebhookUrl() != null ? key.getWebhookUrl() : "");
                                result.put("rrn", key.getRrn() != null ? key.getRrn() : "");
                                result.put("duplicateAttempts", "0");
                        }
                } catch (Exception e) {
                        log.error("[IDEMPOTENCY] Cannot read status from PostgreSQL | txnId={}", txnId);
                }

                return result;
        }
}
