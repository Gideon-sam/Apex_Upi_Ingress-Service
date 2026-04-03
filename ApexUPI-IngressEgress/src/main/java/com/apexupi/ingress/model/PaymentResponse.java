package com.apexupi.ingress.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentResponse {
    private String status;
    @JsonProperty("txn_id")
    private String txnId;
    private String message;
    private String reason;
    @JsonProperty("attempt_number")
    private Integer attemptNumber;
    @JsonProperty("rejected_at")
    private String rejectedAt;
    @JsonProperty("queued_at")
    private String queuedAt;
    private String note;
}
