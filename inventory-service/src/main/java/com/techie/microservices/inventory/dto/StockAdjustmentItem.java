package com.techie.microservices.inventory.dto;

public record StockAdjustmentItem(
        String skuCode,
        Integer quantity
) {
}
