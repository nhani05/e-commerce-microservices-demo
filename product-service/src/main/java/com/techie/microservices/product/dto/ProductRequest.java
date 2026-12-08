package com.techie.microservices.product.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProductRequest(
        String id,
        String name,
        String description,
        String skuCode,
        BigDecimal price,
        BigDecimal originalPrice,
        String brand,
        String storage,
        String ram,
        String color,
        String imageUrl,
        String screenSize,
        String chipset,
        String battery,
        String camera,
        String os,
        Boolean featured,
        Boolean flashSale,
        Boolean installmentZeroPercent,
        BigDecimal tradeInSubsidy,
        BigDecimal smemberDiscount,
        Integer warrantyMonths,
        List<String> promotions
) {
}
