package com.techie.microservices.product.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Document(value = "product")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Product {
    @Id
    private String id;
    private String name;
    private String description;
    private String skuCode;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private String brand;
    private String storage;
    private String ram;
    private String color;
    private String imageUrl;
    private String screenSize;
    private String chipset;
    private String battery;
    private String camera;
    private String os;
    private Boolean featured;
    private Boolean flashSale;
    private Boolean installmentZeroPercent;
    private BigDecimal tradeInSubsidy;
    private BigDecimal smemberDiscount;
    private Integer warrantyMonths;
    private List<String> promotions;
    private Double averageRating;
    private Integer reviewCount;
    private Instant createdAt;
}
