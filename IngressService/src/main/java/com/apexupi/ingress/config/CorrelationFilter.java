package com.apexupi.ingress.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * Correlation ID Filter
 * 
 * Every request entering the Ingress Service gets a unique Correlation ID.
 * If the upstream service (API Gateway / TPAP) sends X-Correlation-ID, we use
 * it.
 * If not, we generate a UUID.
 * 
 * The Correlation ID is:
 * 1. Stored in MDC (Mapped Diagnostic Context) — automatically available to all
 * loggers
 * 2. Added to the response header — so the caller can trace it
 * 3. Available via MDC.get("correlationId") in any service class
 */
@Component
@Order(1)
public class CorrelationFilter implements Filter {

    private static final String CORRELATION_HEADER = "X-Correlation-ID";
    private static final String MDC_CORRELATION_KEY = "correlationId";

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) servletRequest;
        HttpServletResponse httpResponse = (HttpServletResponse) servletResponse;

        // Read from header or generate new UUID
        String correlationId = httpRequest.getHeader(CORRELATION_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        // Store in MDC — every log line in this thread will include it
        MDC.put(MDC_CORRELATION_KEY, correlationId);

        // Add to response header so the caller can trace
        httpResponse.setHeader(CORRELATION_HEADER, correlationId);

        try {
            chain.doFilter(servletRequest, servletResponse);
        } finally {
            MDC.remove(MDC_CORRELATION_KEY);
        }
    }
}
