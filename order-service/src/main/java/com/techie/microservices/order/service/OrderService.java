package com.techie.microservices.order.service;

import com.techie.microservices.order.client.InventoryClient;
import com.techie.microservices.order.dto.*;
import com.techie.microservices.order.dto.CheckoutRequest.CheckoutItemRequest;
import com.techie.microservices.order.dto.OrderResponse.OrderItemResponse;
import com.techie.microservices.order.dto.OrderStatsResponse.TopProductMetric;
import com.techie.microservices.order.event.OrderPlacedEvent;
import com.techie.microservices.order.model.Order;
import com.techie.microservices.order.model.OrderItem;
import com.techie.microservices.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {
    private final OrderRepository orderRepository;
    private final InventoryClient inventoryClient;
    private final VoucherService voucherService;
    private final KafkaTemplate<String, OrderPlacedEvent> kafkaTemplate;

    @Transactional
    public void placeOrder(OrderRequest orderRequest) {
        boolean isProductInStock = inventoryClient.isInStock(orderRequest.skuCode(), orderRequest.quantity());
        if (!isProductInStock) {
            throw new RuntimeException("Product with SkuCode " + orderRequest.skuCode() + " is not in stock");
        }

        BigDecimal unitPrice = orderRequest.price() == null ? BigDecimal.ZERO : orderRequest.price();
        int qty = orderRequest.quantity() == null ? 1 : orderRequest.quantity();
        BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(qty));

        String firstName = orderRequest.userDetails() != null && orderRequest.userDetails().firstName() != null
                ? orderRequest.userDetails().firstName() : "Demo";
        String lastName = orderRequest.userDetails() != null && orderRequest.userDetails().lastName() != null
                ? orderRequest.userDetails().lastName() : "Smember";
        String email = orderRequest.userDetails() != null && orderRequest.userDetails().email() != null
                ? orderRequest.userDetails().email() : "learner@example.com";

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .skuCode(orderRequest.skuCode())
                .price(total)
                .quantity(qty)
                .customerName((firstName + " " + lastName).trim())
                .customerEmail(email)
                .deliveryType("HOME_DELIVERY")
                .paymentMethod("COD")
                .paymentStatus("UNPAID")
                .paymentPlan("FULL")
                .installmentMonths(0)
                .status("PENDING")
                .subtotal(total)
                .discountAmount(BigDecimal.ZERO)
                .smemberDiscount(BigDecimal.ZERO)
                .warrantyFee(BigDecimal.ZERO)
                .tradeInEstimate(BigDecimal.ZERO)
                .totalAmount(total)
                .build();

        OrderItem item = OrderItem.builder()
                .order(order)
                .skuCode(orderRequest.skuCode())
                .productName(orderRequest.skuCode())
                .price(unitPrice)
                .quantity(qty)
                .lineTotal(total)
                .build();
        order.setItems(new ArrayList<>(List.of(item)));
        orderRepository.save(order);

        sendOrderPlacedEventSafely(order.getOrderNumber(), email, firstName, lastName);
    }

    @Transactional
    public OrderResponse checkout(CheckoutRequest request) {
        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giỏ hàng đang trống");
        }
        String email = request.email() == null || request.email().isBlank()
                ? "smember@cellphones.vn"
                : request.email().trim();
        String firstName = request.firstName() == null || request.firstName().isBlank()
                ? "Khách"
                : request.firstName().trim();
        String lastName = request.lastName() == null ? "" : request.lastName().trim();
        String fullName = (lastName + " " + firstName).trim();

        BigDecimal subtotal = BigDecimal.ZERO;
        int totalQty = 0;
        List<StockAdjustmentDto> stockDeductions = new ArrayList<>();

        for (CheckoutItemRequest itemReq : request.items()) {
            if (itemReq.skuCode() == null || itemReq.skuCode().isBlank()
                    || itemReq.quantity() == null || itemReq.quantity() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thông tin sản phẩm trong giỏ không hợp lệ");
            }
            BigDecimal unitPrice = itemReq.price() == null ? BigDecimal.ZERO : itemReq.price();
            subtotal = subtotal.add(unitPrice.multiply(BigDecimal.valueOf(itemReq.quantity())));
            totalQty += itemReq.quantity();
            stockDeductions.add(new StockAdjustmentDto(itemReq.skuCode(), itemReq.quantity()));
        }

        // Tính chiết khấu hạng thành viên Smember
        String tier = request.smemberTier() == null || request.smemberTier().isBlank()
                ? "S-MEM"
                : request.smemberTier().trim().toUpperCase(Locale.ROOT);
        BigDecimal smemberDiscount = calculateSmemberDiscount(tier, subtotal);

        // Cộng phí gói bảo hành mở rộng CellphoneS (nếu có)
        BigDecimal warrantyFee = request.warrantyFee() != null && request.warrantyFee().compareTo(BigDecimal.ZERO) > 0
                ? request.warrantyFee()
                : BigDecimal.ZERO;

        // Kiểm tra & trừ lượt dùng Voucher
        String normalizedVoucher = request.voucherCode() != null && !request.voucherCode().isBlank()
                ? request.voucherCode().trim().toUpperCase(Locale.ROOT)
                : null;
        BigDecimal voucherDiscount = voucherService.consumeVoucherIfPresent(normalizedVoucher, subtotal);
        BigDecimal totalDiscount = voucherDiscount.add(smemberDiscount);

        BigDecimal totalAmount = subtotal.add(warrantyFee).subtract(totalDiscount).max(BigDecimal.ZERO);

        try {
            inventoryClient.deductStock(stockDeductions);
        } catch (RestClientResponseException ex) {
            log.warn("Inventory deduction rejected: {}", ex.getResponseBodyAsString());
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Một hoặc nhiều sản phẩm trong giỏ không đủ tồn kho tại chi nhánh. Vui lòng kiểm tra lại số lượng!"
            );
        } catch (Exception ex) {
            log.error("Failed calling Inventory Service for deduction", ex);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Không thể kết nối hệ thống kho CellphoneS. Vui lòng thử lại sau giây lát!"
            );
        }

        String primarySku = request.items().get(0).skuCode();
        String skuSummary = request.items().size() > 1
                ? primarySku + " (+" + (request.items().size() - 1) + " sản phẩm)"
                : primarySku;

        String deliveryType = request.deliveryType() == null || request.deliveryType().isBlank()
                ? "HOME_DELIVERY"
                : request.deliveryType().trim().toUpperCase(Locale.ROOT);
        String paymentPlan = request.paymentPlan() == null || request.paymentPlan().isBlank()
                ? "FULL"
                : request.paymentPlan().trim().toUpperCase(Locale.ROOT);
        int installmentMonths = "INSTALLMENT_0".equals(paymentPlan)
                ? (request.installmentMonths() != null && request.installmentMonths() > 0 ? request.installmentMonths() : 6)
                : 0;

        String paymentMethod = request.paymentMethod() == null || request.paymentMethod().isBlank()
                ? "COD"
                : request.paymentMethod().trim().toUpperCase(Locale.ROOT);
        String initialPaymentStatus = ("COD".equals(paymentMethod) || "STORE_PAY".equals(paymentMethod))
                ? "UNPAID"
                : ("INSTALLMENT_0".equals(paymentPlan) ? "INSTALLMENT_PENDING" : "PAID");

        String finalAddress = "STORE_PICKUP".equals(deliveryType) && request.pickupStore() != null && !request.pickupStore().isBlank()
                ? "Nhận tại CH: " + request.pickupStore().trim()
                : (request.shippingAddress() != null ? request.shippingAddress().trim() : "");

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .skuCode(skuSummary)
                .price(totalAmount)
                .quantity(totalQty)
                .customerName(fullName)
                .customerEmail(email)
                .customerPhone(request.phone() != null ? request.phone().trim() : "")
                .shippingAddress(finalAddress)
                .deliveryType(deliveryType)
                .pickupStore(request.pickupStore())
                .paymentMethod(paymentMethod)
                .paymentStatus(initialPaymentStatus)
                .paymentPlan(paymentPlan)
                .installmentMonths(installmentMonths)
                .warrantyPackage(request.warrantyPackage())
                .warrantyFee(warrantyFee)
                .tradeInDevice(request.tradeInDevice())
                .tradeInEstimate(request.tradeInEstimate() != null ? request.tradeInEstimate() : BigDecimal.ZERO)
                .smemberTier(tier)
                .smemberDiscount(smemberDiscount)
                .status("PENDING")
                .subtotal(subtotal)
                .discountAmount(voucherDiscount)
                .voucherCode(normalizedVoucher)
                .totalAmount(totalAmount)
                .note(request.note() != null ? request.note().trim() : null)
                .items(new ArrayList<>())
                .build();

        for (CheckoutItemRequest itemReq : request.items()) {
            BigDecimal unitPrice = itemReq.price() == null ? BigDecimal.ZERO : itemReq.price();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(itemReq.quantity()));
            OrderItem item = OrderItem.builder()
                    .order(order)
                    .skuCode(itemReq.skuCode())
                    .productName(itemReq.productName() != null && !itemReq.productName().isBlank()
                            ? itemReq.productName() : itemReq.skuCode())
                    .price(unitPrice)
                    .quantity(itemReq.quantity())
                    .lineTotal(lineTotal)
                    .color(itemReq.color())
                    .storage(itemReq.storage())
                    .build();
            order.getItems().add(item);
        }

        Order saved = orderRepository.save(order);
        sendOrderPlacedEventSafely(
                saved.getOrderNumber(),
                email,
                firstName,
                lastName.isEmpty() ? "Smember" : lastName
        );
        return toOrderResponse(saved);
    }

    private BigDecimal calculateSmemberDiscount(String tier, BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(new BigDecimal("1000000")) < 0) {
            return BigDecimal.ZERO;
        }
        return switch (tier) {
            case "S-VIP" -> subtotal.multiply(new BigDecimal("0.01"))
                    .setScale(0, RoundingMode.HALF_UP)
                    .min(new BigDecimal("500000"));
            case "S-STUDENT" -> subtotal.multiply(new BigDecimal("0.008"))
                    .setScale(0, RoundingMode.HALF_UP)
                    .min(new BigDecimal("350000"));
            case "S-MEM" -> subtotal.multiply(new BigDecimal("0.005"))
                    .setScale(0, RoundingMode.HALF_UP)
                    .min(new BigDecimal("250000"));
            default -> BigDecimal.ZERO;
        };
    }

    public List<OrderResponse> getOrders(String email, String status) {
        List<Order> base = (email != null && !email.isBlank())
                ? orderRepository.findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(email.trim())
                : orderRepository.findAllByOrderByCreatedAtDesc();

        return base.stream()
                .filter(o -> status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)
                        || status.trim().equalsIgnoreCase(o.getStatus()))
                .map(this::toOrderResponse)
                .toList();
    }

    public OrderResponse getOrderByRef(String ref) {
        Order order = orderRepository.findByOrderNumber(ref)
                .orElseGet(() -> {
                    try {
                        Long id = Long.parseLong(ref);
                        return orderRepository.findById(id).orElse(null);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                });
        if (order == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng: " + ref);
        }
        return toOrderResponse(order);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long id, OrderStatusUpdateRequest request) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));

        String oldStatus = order.getStatus() == null ? "PENDING" : order.getStatus();
        String newStatus = request.status() == null || request.status().isBlank()
                ? oldStatus
                : request.status().trim().toUpperCase(Locale.ROOT);

        if (!"CANCELLED".equalsIgnoreCase(oldStatus) && "CANCELLED".equalsIgnoreCase(newStatus)) {
            List<StockAdjustmentDto> restores = order.getItems().stream()
                    .map(i -> new StockAdjustmentDto(i.getSkuCode(), i.getQuantity()))
                    .toList();
            if (!restores.isEmpty()) {
                try {
                    inventoryClient.restoreStock(restores);
                } catch (Exception ex) {
                    log.warn("Could not restore inventory on order cancellation {}: {}", order.getOrderNumber(), ex.getMessage());
                }
            }
            if ("PAID".equalsIgnoreCase(order.getPaymentStatus())) {
                order.setPaymentStatus("REFUNDED");
            }
        }

        if ("DELIVERED".equalsIgnoreCase(newStatus) && "UNPAID".equalsIgnoreCase(order.getPaymentStatus())) {
            order.setPaymentStatus("PAID");
        }

        if (request.paymentStatus() != null && !request.paymentStatus().isBlank()) {
            order.setPaymentStatus(request.paymentStatus().trim().toUpperCase(Locale.ROOT));
        }

        order.setStatus(newStatus);
        return toOrderResponse(orderRepository.save(order));
    }

    public OrderStatsResponse getStats() {
        List<Order> allOrders = orderRepository.findAll();
        Map<String, Long> breakdown = new LinkedHashMap<>();
        for (String st : List.of("PENDING", "CONFIRMED", "SHIPPING", "DELIVERED", "CANCELLED")) {
            breakdown.put(st, 0L);
        }

        BigDecimal totalRevenue = BigDecimal.ZERO;
        long activeOrderCount = 0;
        Map<String, TopProductAccumulator> productMap = new HashMap<>();

        for (Order o : allOrders) {
            String st = o.getStatus() == null ? "PENDING" : o.getStatus().toUpperCase(Locale.ROOT);
            breakdown.put(st, breakdown.getOrDefault(st, 0L) + 1L);

            if (!"CANCELLED".equalsIgnoreCase(st)) {
                BigDecimal orderTotal = o.getTotalAmount() != null
                        ? o.getTotalAmount()
                        : (o.getPrice() != null ? o.getPrice() : BigDecimal.ZERO);
                totalRevenue = totalRevenue.add(orderTotal);
                activeOrderCount++;

                for (OrderItem item : o.getItems()) {
                    TopProductAccumulator acc = productMap.computeIfAbsent(
                            item.getSkuCode(),
                            sku -> new TopProductAccumulator(sku, item.getProductName() != null ? item.getProductName() : sku)
                    );
                    int qty = item.getQuantity() == null ? 0 : item.getQuantity();
                    BigDecimal lineRev = item.getLineTotal() != null ? item.getLineTotal() : BigDecimal.ZERO;
                    acc.unitsSold += qty;
                    acc.revenue = acc.revenue.add(lineRev);
                }
            }
        }

        BigDecimal avgOrderValue = activeOrderCount == 0
                ? BigDecimal.ZERO
                : totalRevenue.divide(BigDecimal.valueOf(activeOrderCount), 0, RoundingMode.HALF_UP);

        List<TopProductMetric> topProducts = productMap.values().stream()
                .sorted(Comparator.comparing((TopProductAccumulator a) -> a.revenue).reversed())
                .limit(6)
                .map(a -> new TopProductMetric(a.skuCode, a.productName, a.unitsSold, a.revenue))
                .collect(Collectors.toList());

        return new OrderStatsResponse(
                totalRevenue,
                allOrders.size(),
                breakdown.getOrDefault("PENDING", 0L),
                breakdown.getOrDefault("CONFIRMED", 0L),
                breakdown.getOrDefault("SHIPPING", 0L),
                breakdown.getOrDefault("DELIVERED", 0L),
                breakdown.getOrDefault("CANCELLED", 0L),
                avgOrderValue,
                breakdown,
                topProducts
        );
    }

    private void sendOrderPlacedEventSafely(String orderNumber, String email, String firstName, String lastName) {
        try {
            OrderPlacedEvent event = new OrderPlacedEvent();
            event.setOrderNumber(orderNumber);
            event.setEmail(email);
            event.setFirstName(firstName);
            event.setLastName(lastName);
            log.info("Sending OrderPlacedEvent {} to Kafka topic order-placed", event);
            kafkaTemplate.send("order-placed", event);
        } catch (Exception ex) {
            log.warn("Kafka notification skipped or deferred for order {}: {}", orderNumber, ex.getMessage());
        }
    }

    private String generateOrderNumber() {
        return "CPS" + UUID.randomUUID().toString().replace("-", "").substring(0, 7).toUpperCase(Locale.ROOT);
    }

    private OrderResponse toOrderResponse(Order o) {
        List<OrderItemResponse> itemResponses = (o.getItems() == null ? List.<OrderItem>of() : o.getItems())
                .stream()
                .map(i -> new OrderItemResponse(
                        i.getId(),
                        i.getSkuCode(),
                        i.getProductName(),
                        i.getPrice(),
                        i.getQuantity(),
                        i.getLineTotal(),
                        i.getColor(),
                        i.getStorage()
                ))
                .toList();

        BigDecimal total = o.getTotalAmount() != null
                ? o.getTotalAmount()
                : (o.getPrice() != null ? o.getPrice() : BigDecimal.ZERO);
        BigDecimal sub = o.getSubtotal() != null ? o.getSubtotal() : total;

        return new OrderResponse(
                o.getId(),
                o.getOrderNumber(),
                o.getSkuCode(),
                o.getPrice() != null ? o.getPrice() : total,
                o.getQuantity() != null ? o.getQuantity() : 1,
                o.getCustomerName(),
                o.getCustomerEmail(),
                o.getCustomerPhone(),
                o.getShippingAddress(),
                o.getDeliveryType() != null ? o.getDeliveryType() : "HOME_DELIVERY",
                o.getPickupStore(),
                o.getPaymentMethod() != null ? o.getPaymentMethod() : "COD",
                o.getPaymentStatus() != null ? o.getPaymentStatus() : "UNPAID",
                o.getPaymentPlan() != null ? o.getPaymentPlan() : "FULL",
                o.getInstallmentMonths() != null ? o.getInstallmentMonths() : 0,
                o.getWarrantyPackage(),
                o.getWarrantyFee() != null ? o.getWarrantyFee() : BigDecimal.ZERO,
                o.getTradeInDevice(),
                o.getTradeInEstimate() != null ? o.getTradeInEstimate() : BigDecimal.ZERO,
                o.getSmemberTier() != null ? o.getSmemberTier() : "S-MEM",
                o.getSmemberDiscount() != null ? o.getSmemberDiscount() : BigDecimal.ZERO,
                o.getStatus() != null ? o.getStatus() : "PENDING",
                sub,
                o.getDiscountAmount() != null ? o.getDiscountAmount() : BigDecimal.ZERO,
                o.getVoucherCode(),
                total,
                o.getNote(),
                o.getCreatedAt(),
                o.getUpdatedAt(),
                itemResponses
        );
    }

    private static class TopProductAccumulator {
        final String skuCode;
        final String productName;
        long unitsSold = 0;
        BigDecimal revenue = BigDecimal.ZERO;

        TopProductAccumulator(String skuCode, String productName) {
            this.skuCode = skuCode;
            this.productName = productName;
        }
    }
}
