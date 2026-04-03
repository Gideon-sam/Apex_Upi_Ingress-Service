package com.apexupi.ingress.service;

import org.springframework.stereotype.Service;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class MetricsService {

    private final AtomicInteger totalReceived = new AtomicInteger(0);
    private final AtomicInteger totalAcceptedQueue = new AtomicInteger(0);
    private final AtomicInteger totalRejectedDuplicates = new AtomicInteger(0);
    private final AtomicInteger totalProcessedSuccess = new AtomicInteger(0);

    public void incrementReceived() {
        totalReceived.incrementAndGet();
    }

    public void incrementAccepted() {
        totalAcceptedQueue.incrementAndGet();
    }

    public void incrementRejected() {
        totalRejectedDuplicates.incrementAndGet();
    }

    public void incrementProcessed() {
        totalProcessedSuccess.incrementAndGet();
    }

    public int getTotalReceived() {
        return totalReceived.get();
    }

    public int getTotalAcceptedQueue() {
        return totalAcceptedQueue.get();
    }

    public int getTotalRejectedDuplicates() {
        return totalRejectedDuplicates.get();
    }

    public int getTotalProcessedSuccess() {
        return totalProcessedSuccess.get();
    }

    public void reset() {
        totalReceived.set(0);
        totalAcceptedQueue.set(0);
        totalRejectedDuplicates.set(0);
        totalProcessedSuccess.set(0);
    }
}
