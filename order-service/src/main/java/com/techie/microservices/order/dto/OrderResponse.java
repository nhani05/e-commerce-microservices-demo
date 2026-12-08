package com.techie.microservices.order.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        String orderNumber,
        String skuCode,
        BigDecimal price,
        Integer quantity,
        String customerName,
        String customerEmail,
        String customerPhone,
        String shippingAddress,
        String deliveryType,
        String pickupStore,
        String paymentMethod,
        String paymentStatus,
        String paymentPlan,
        Integer installmentMonths,
        String warrantyPackage,
        BigDecimal warrantyFee,
        String tradeInDevice,
        BigDecimal tradeInEstimate,
        String smemberTier,
        BigDecimal smemberDiscount,
        String status,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        String voucherCode,
        BigDecimal totalAmount,
        String note,
        Instant createdAt,
        Instant updatedAt,
        List<OrderItemResponse> items
) {
    public record OrderItemResponse(
            Long id,
            String skuCode,
            String productName,
            BigDecimal price,
            Integer quantity,
            BigDecimal lineTotal,
            String color,
            String storage
    ) {
    }
}
