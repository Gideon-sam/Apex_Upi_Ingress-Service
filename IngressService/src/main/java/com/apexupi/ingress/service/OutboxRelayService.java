package com.apexupi.ingress.service;

import com.apexupi.ingress.model.OutboxEvent;
import com.apexupi.ingress.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxRelayService {

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    private static final int MAX_RETRIES = 10; // Kafka needs ~50s to boot = 10 x 5s retries

    /**
     * Scheduled job runs every 5 seconds.
     * Picks up all PENDING outbox events.
     * Retries publishing them to Kafka.
     * On success: mark SENT
     * On failure: increment retry_count
     * After 3 failures: mark DEAD (dead-letter)
     */
    /**
     * Rescue DEAD events back to PENDING so the relay will retry them.
     * Call this after Kafka recovers during a demo.
     */
    public int rescueDead() {
        List<OutboxEvent> deadEvents = outboxRepository.findByStatus("DEAD");
        for (OutboxEvent e : deadEvents) {
            e.setStatus("PENDING");
            e.setRetryCount(0);
            outboxRepository.save(e);
        }
        log.info("[OUTBOX-RELAY] ♻ Rescued {} DEAD events back to PENDING", deadEvents.size());
        return deadEvents.size();
    }

    @Scheduled(fixedRate = 5000)
    public void relayPendingEvents() {
        List<OutboxEvent> pendingEvents = outboxRepository.findByStatus("PENDING");

        if (pendingEvents.isEmpty()) {
            return;
        }

        log.info("[OUTBOX-RELAY] Found {} PENDING events to relay", pendingEvents.size());

        for (OutboxEvent event : pendingEvents) {
            try {
                // Attempt synchronous send for outbox relay (we want confirmation)
                kafkaTemplate.send(event.getTopic(), event.getTxnId(), event.getPayload()).get();

                event.setStatus("SENT");
                outboxRepository.save(event);
                log.info("[OUTBOX-RELAY] ✓ Successfully relayed | txnId={} | topic={}",
                        event.getTxnId(), event.getTopic());

            } catch (Exception ex) {
                event.setRetryCount(event.getRetryCount() + 1);

                if (event.getRetryCount() >= MAX_RETRIES) {
                    event.setStatus("DEAD");
                    log.error("[OUTBOX-RELAY] ✗ DEAD after {} retries | txnId={} | error={}",
                            MAX_RETRIES, event.getTxnId(), ex.getMessage());
                } else {
                    log.warn("[OUTBOX-RELAY] ⚠ Retry {}/{} failed | txnId={} | error={}",
                            event.getRetryCount(), MAX_RETRIES, event.getTxnId(), ex.getMessage());
                }

                outboxRepository.save(event);
            }
        }
    }
}
