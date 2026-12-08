package com.techie.microservices.order.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record VoucherDtos() {
    public record VoucherRequest(
            String code,
            String description,
            String discountType,
            BigDecimal discountValue,
            BigDecimal minOrderAmount,
            BigDecimal maxDiscountAmount,
            Integer usageLimit,
            Boolean active,
            Instant expiresAt
    ) {
    }

    public record VoucherValidateRequest(
            String code,
            BigDecimal subtotal
    ) {
    }

    public record VoucherValidateResponse(
            boolean valid,
            String code,
            String description,
            BigDecimal discountAmount,
            BigDecimal finalTotal,
            String message
    ) {
    }
}
