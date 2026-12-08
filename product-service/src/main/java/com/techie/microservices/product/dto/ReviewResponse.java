package com.techie.microservices.product.dto;

import java.time.Instant;

public record ReviewResponse(
        String id,
        String productId,
        String skuCode,
        String customerName,
        String customerEmail,
        Integer rating,
        String comment,
        Instant createdAt
) {
}
