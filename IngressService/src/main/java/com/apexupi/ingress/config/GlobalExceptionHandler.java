package com.apexupi.ingress.config;

import com.apexupi.ingress.exception.DuplicateTransactionException;
import com.apexupi.ingress.exception.KafkaUnavailableException;
import com.apexupi.ingress.exception.RateLimitExceededException;
import com.apexupi.ingress.model.PaymentResponse;
import com.apexupi.ingress.model.ValidationError;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<PaymentResponse> handleValidationException(MethodArgumentNotValidException ex) {
        List<ValidationError> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ValidationError(
                        error.getField(),
                        error.getRejectedValue() != null ? error.getRejectedValue().toString() : "null",
                        error.getDefaultMessage()))
                .collect(Collectors.toList());

        PaymentResponse response = PaymentResponse.builder()
                .status("REJECTED")
                .errorCode("ERR_VALIDATION_FAILED")
                .message("Request validation failed")
                .errors(errors)
                .rejectedAt(LocalDateTime.now(ZoneOffset.UTC).toString())
                .build();

        log.warn("[VALIDATE] ✗ Validation failed: {}", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(DuplicateTransactionException.class)
    public ResponseEntity<PaymentResponse> handleDuplicateTransaction(DuplicateTransactionException ex) {
        PaymentResponse response = PaymentResponse.builder()
                .status("REJECTED")
                .errorCode("ERR_DUPLICATE_TXN")
                .txnId(ex.getTxnId())
                .message("Duplicate Reqpay blocked by idempotency gate")
                .firstSeenAt(ex.getFirstSeenAt())
                .attemptNumber(ex.getAttemptNumber())
                .rejectedAt(LocalDateTime.now(ZoneOffset.UTC).toString())
                .build();

        log.warn("[RATE-LIMIT] ✗ Duplicate txnId={} | attempts={}", ex.getTxnId(), ex.getAttemptNumber()); // can also
                                                                                                           // use
                                                                                                           // [INGRESS]
                                                                                                           // prefix
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<PaymentResponse> handleRateLimit(RateLimitExceededException ex) {
        PaymentResponse response = PaymentResponse.builder()
                .status("REJECTED")
                .errorCode("ERR_RATE_LIMIT_EXCEEDED")
                .message(ex.getMessage())
                .limit(ex.getLimit())
                .windowSecs(ex.getWindowSecs())
                .retryAfter(ex.getRetryAfter())
                .rejectedAt(LocalDateTime.now(ZoneOffset.UTC).toString())
                .build();

        log.warn("[RATE-LIMIT] ✗ Rate limit exceeded: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(response);
    }

    @ExceptionHandler(KafkaUnavailableException.class)
    public ResponseEntity<PaymentResponse> handleKafkaUnavailable(KafkaUnavailableException ex) {
        PaymentResponse response = PaymentResponse.builder()
                .status("REJECTED")
                .errorCode("ERR_SERVICE_UNAVAILABLE")
                .message("Payment queue temporarily unavailable — circuit breaker open")
                .retryAfter(30L)
                .rejectedAt(LocalDateTime.now(ZoneOffset.UTC).toString())
                .build();

        log.error("[CIRCUIT-BREAKER] ✗ Returning 503: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<PaymentResponse> handleGenericException(Exception ex) {
        log.error("[INGRESS] ✗ Unhandled exception: ", ex);
        PaymentResponse response = PaymentResponse.builder()
                .status("REJECTED")
                .errorCode("ERR_INTERNAL_SERVER_ERROR")
                .message("Internal processing error")
                .rejectedAt(LocalDateTime.now(ZoneOffset.UTC).toString())
                .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
