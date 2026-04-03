package com.apexupi.ingress.exception;

public class RateLimitExceededException extends RuntimeException {
    private final int limit;
    private final long windowSecs;
    private final long retryAfter;

    public RateLimitExceededException(String message, int limit, long windowSecs, long retryAfter) {
        super(message);
        this.limit = limit;
        this.windowSecs = windowSecs;
        this.retryAfter = retryAfter;
    }

    public int getLimit() {
        return limit;
    }

    public long getWindowSecs() {
        return windowSecs;
    }

    public long getRetryAfter() {
        return retryAfter;
    }
}
