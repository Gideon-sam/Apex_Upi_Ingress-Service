package com.apexupi.ingress.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RateLimitResult {
    private boolean allowed;
    private long currentCount;
    private int limit;
    private long retryAfterSecs;
}
