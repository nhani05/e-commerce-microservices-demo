package com.techie.microservices.order.dto;

import java.math.BigDecimal;
import java.util.List;

public record CheckoutRequest(
        String firstName,
        String lastName,
        String email,
        String phone,
        String shippingAddress,
        String deliveryType,
        String pickupStore,
        String paymentMethod,
        String paymentPlan,
        Integer installmentMonths,
        String warrantyPackage,
        BigDecimal warrantyFee,
        String tradeInDevice,
        BigDecimal tradeInEstimate,
        String smemberTier,
        String voucherCode,
        String note,
        List<CheckoutItemRequest> items
) {
    public record CheckoutItemRequest(
            String skuCode,
            String productName,
            BigDecimal price,
            Integer quantity,
            String color,
            String storage
    ) {
    }
}
