package com.apexupi.ingress.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class PaymentRequest {
    @JsonProperty("txn_id")
    private String txnId;
    private Double amount;
    @JsonProperty("payer_vpa")
    private String payerVpa;
    @JsonProperty("payee_vpa")
    private String payeeVpa;
    @JsonProperty("webhook_url")
    private String webhookUrl;
    private String timestamp;
}
