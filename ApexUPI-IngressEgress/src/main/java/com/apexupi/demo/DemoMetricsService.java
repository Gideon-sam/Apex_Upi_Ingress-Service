package com.apexupi.demo;

import org.springframework.stereotype.Service;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;

@Service
public class DemoMetricsService {

    private final AtomicInteger totalReceived = new AtomicInteger(0);
    private final AtomicInteger totalAccepted = new AtomicInteger(0);
    private final AtomicInteger totalRejectedDuplicates = new AtomicInteger(0);
    private final AtomicInteger redisKeysStored = new AtomicInteger(0);
    private final AtomicInteger webhooksDelivered = new AtomicInteger(0);
    private final AtomicInteger duplicateAttemptsBlocked = new AtomicInteger(0);
    private final AtomicInteger noCheckEntries = new AtomicInteger(0);

    // Store recent transactions for the demo dashboard
    private final Map<String, DemoTransaction> transactions = new ConcurrentHashMap<>();

    public void incrementTotalReceived() {
        totalReceived.incrementAndGet();
    }

    public void incrementTotalAccepted() {
        totalAccepted.incrementAndGet();
    }

    public void incrementTotalRejectedDuplicates() {
        totalRejectedDuplicates.incrementAndGet();
    }

    public void incrementRedisKeysStored() {
        redisKeysStored.incrementAndGet();
    }

    public void incrementWebhooksDelivered() {
        webhooksDelivered.incrementAndGet();
    }

    public void recordDuplicateAttempt() {
        duplicateAttemptsBlocked.incrementAndGet();
    }

    public void incrementNoCheckEntries() {
        noCheckEntries.incrementAndGet();
    }

    public void initTransaction(String txnId) {
        transactions.put(txnId, new DemoTransaction(txnId));
    }

    public void updateIngressStatus(String txnId, String status) {
        DemoTransaction t = transactions.get(txnId);
        if (t != null) {
            t.setIngressStatus(status);
        }
    }

    public void updateProcessingStatus(String txnId, String status) {
        DemoTransaction t = transactions.get(txnId);
        if (t != null) {
            t.setProcessingStatus(status);
        }
    }

    public void markWebhookDelivered(String txnId) {
        DemoTransaction t = transactions.get(txnId);
        if (t != null) {
            t.setWebhookDelivered(true);
            t.setEndToEndTimeMs(System.currentTimeMillis() - t.getStartTime());
        }
    }

    public int getTotalReceived() {
        return totalReceived.get();
    }

    public int getTotalAccepted() {
        return totalAccepted.get();
    }

    public int getTotalRejectedDuplicates() {
        return totalRejectedDuplicates.get();
    }

    public int getRedisKeysStored() {
        return redisKeysStored.get();
    }

    public int getWebhooksDelivered() {
        return webhooksDelivered.get();
    }

    public int getDuplicateAttemptsBlocked() {
        return duplicateAttemptsBlocked.get();
    }

    public int getWithRedisKafkaEntries() {
        return totalAccepted.get();
    }

    public int getWithoutRedisKafkaEntries() {
        return noCheckEntries.get();
    }

    public List<DemoTransaction> getRecentTransactions() {
        List<DemoTransaction> list = new ArrayList<>(transactions.values());
        Collections.reverse(list);
        return list.size() > 10 ? list.subList(0, 10) : list;
    }

    public static class DemoTransaction {
        private String txnId;
        private String ingressStatus;
        private String processingStatus;
        private boolean webhookDelivered;
        private long endToEndTimeMs;
        private long startTime;

        public DemoTransaction(String txnId) {
            this.txnId = txnId;
            this.startTime = System.currentTimeMillis();
        }

        public String getTxnId() {
            return txnId;
        }

        public String getIngressStatus() {
            return ingressStatus;
        }

        public void setIngressStatus(String ingressStatus) {
            this.ingressStatus = ingressStatus;
        }

        public String getProcessingStatus() {
            return processingStatus;
        }

        public void setProcessingStatus(String processingStatus) {
            this.processingStatus = processingStatus;
        }

        public boolean isWebhookDelivered() {
            return webhookDelivered;
        }

        public void setWebhookDelivered(boolean webhookDelivered) {
            this.webhookDelivered = webhookDelivered;
        }

        public long getEndToEndTimeMs() {
            return endToEndTimeMs;
        }

        public void setEndToEndTimeMs(long endToEndTimeMs) {
            this.endToEndTimeMs = endToEndTimeMs;
        }

        public long getStartTime() {
            return startTime;
        }
    }
}
