package com.apexupi.ingress.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentResponse {

    private String status;

    @JsonProperty("error_code")
    private String errorCode;

    @JsonProperty("txn_id")
    private String txnId;

    private String rrn;
    private String message;

    @JsonProperty("queued_at")
    private String queuedAt;

    @JsonProperty("estimated_time")
    private String estimatedTime;

    @JsonProperty("webhook_url")
    private String webhookUrl;

    @JsonProperty("ingress_node")
    private String ingressNode;

    @JsonProperty("processing_ms")
    private Long processingMs;

    @JsonProperty("first_seen_at")
    private String firstSeenAt;

    @JsonProperty("attempt_number")
    private Integer attemptNumber;

    @JsonProperty("rejected_at")
    private String rejectedAt;

    private Integer limit;

    @JsonProperty("window_secs")
    private Long windowSecs;

    @JsonProperty("retry_after")
    private Long retryAfter;

    private List<ValidationError> errors;
}
