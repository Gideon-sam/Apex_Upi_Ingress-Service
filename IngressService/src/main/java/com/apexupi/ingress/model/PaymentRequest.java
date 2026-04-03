package com.apexupi.ingress.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.AssertTrue;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequest {

    @NotBlank(message = "txn_id is required")
    @Pattern(regexp = "TXN[0-9]{8}[A-Z]{4}[0-9]{6}", message = "txn_id must follow UPI standard format")
    @JsonProperty("txn_id")
    private String txnId;

    @NotNull(message = "amount is required")
    @Positive(message = "amount must be > 0")
    @Max(value = 100000, message = "amount must be <= 100000.00")
    @JsonProperty("amount")
    private Double amount;

    @NotBlank(message = "currency is required")
    @Pattern(regexp = "INR", message = "currency must be INR")
    @JsonProperty("currency")
    private String currency;

    @NotBlank(message = "payer_vpa is required")
    @Pattern(regexp = ".+@.+", message = "invalid VPA format")
    @JsonProperty("payer_vpa")
    private String payerVpa;

    @NotBlank(message = "payee_vpa is required")
    @Pattern(regexp = ".+@.+", message = "invalid VPA format")
    @JsonProperty("payee_vpa")
    private String payeeVpa;

    @NotBlank(message = "payer_bank is required")
    @Pattern(regexp = "^[A-Z]{2,4}$", message = "payer_bank must be 2-4 uppercase letters")
    @JsonProperty("payer_bank")
    private String payerBank;

    @NotBlank(message = "payee_bank is required")
    @Pattern(regexp = "^[A-Z]{2,4}$", message = "payee_bank must be 2-4 uppercase letters")
    @JsonProperty("payee_bank")
    private String payeeBank;

    @NotBlank(message = "purpose_code is required")
    @Pattern(regexp = "^[0-9]{2}$", message = "purpose_code must be 00 to 99")
    @JsonProperty("purpose_code")
    private String purposeCode;

    @JsonProperty("remarks")
    private String remarks;

    @NotBlank(message = "webhook_url is required")
    @Pattern(regexp = "^http(s)?://.*", message = "webhook_url must start with http")
    @JsonProperty("webhook_url")
    private String webhookUrl;

    @JsonProperty("client_ref")
    private String clientRef;

    @NotBlank(message = "timestamp is required")
    @JsonProperty("timestamp")
    private String timestamp;

    @JsonIgnore
    @AssertTrue(message = "payer_vpa and payee_vpa must be different")
    public boolean isVpaDifferent() {
        if (payerVpa == null || payeeVpa == null) {
            return true;
        }
        return !payerVpa.equalsIgnoreCase(payeeVpa);
    }
}
