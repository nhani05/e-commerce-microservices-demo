package com.techie.microservices.order.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record OrderStatsResponse(
        BigDecimal totalRevenue,
        long totalOrders,
        long pendingOrders,
        long confirmedOrders,
        long shippingOrders,
        long deliveredOrders,
        long cancelledOrders,
        BigDecimal averageOrderValue,
        Map<String, Long> statusBreakdown,
        List<TopProductMetric> topProducts
) {
    public record TopProductMetric(
            String skuCode,
            String productName,
            long unitsSold,
            BigDecimal revenue
    ) {
    }
}
