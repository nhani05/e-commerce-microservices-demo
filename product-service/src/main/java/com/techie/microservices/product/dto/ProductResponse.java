package com.techie.microservices.product.dto;

import java.math.BigDecimal;

public record ProductResponse(String id, String name, String description,
                              String skuCode, BigDecimal price,
                             String brand, String storage, String ram, String color) {
}
