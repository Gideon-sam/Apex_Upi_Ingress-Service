package com.apexupi.egress.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentResult {
    @JsonProperty("txn_id")
    private String txnId;
    private String status;
    @JsonProperty("debit_status")
    private String debitStatus;
    @JsonProperty("credit_status")
    private String creditStatus;
    private String rrn;
    @JsonProperty("processed_at")
    private String processedAt;
    @JsonProperty("webhook_url")
    private String webhookUrl;
}
