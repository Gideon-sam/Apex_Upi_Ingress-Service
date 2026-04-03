package com.apexupi.ingress.exception;

public class DuplicateTransactionException extends RuntimeException {
    private final String txnId;
    private final String firstSeenAt;
    private final int attemptNumber;

    public DuplicateTransactionException(String message, String txnId, String firstSeenAt, int attemptNumber) {
        super(message);
        this.txnId = txnId;
        this.firstSeenAt = firstSeenAt;
        this.attemptNumber = attemptNumber;
    }

    public String getTxnId() {
        return txnId;
    }

    public String getFirstSeenAt() {
        return firstSeenAt;
    }

    public int getAttemptNumber() {
        return attemptNumber;
    }
}
