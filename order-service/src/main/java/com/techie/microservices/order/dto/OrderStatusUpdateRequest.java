package com.techie.microservices.order.dto;

public record OrderStatusUpdateRequest(
        String status,
        String paymentStatus
) {
}
