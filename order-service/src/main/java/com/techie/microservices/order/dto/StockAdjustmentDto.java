package com.techie.microservices.order.dto;

public record StockAdjustmentDto(
        String skuCode,
        Integer quantity
) {
}
