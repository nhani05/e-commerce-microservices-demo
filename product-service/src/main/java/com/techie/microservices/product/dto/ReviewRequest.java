package com.techie.microservices.product.dto;

public record ReviewRequest(
        String customerName,
        String customerEmail,
        Integer rating,
        String comment
) {
}
