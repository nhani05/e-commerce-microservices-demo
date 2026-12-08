package com.techie.microservices.order.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "t_orders")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String orderNumber;
    private String skuCode;
    private BigDecimal price;
    private Integer quantity;

    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private String shippingAddress;
    private String paymentMethod;
    private String paymentStatus;
    private String status;

    // Nghiệp vụ CellphoneS
    private String deliveryType;      // HOME_DELIVERY | FAST_2H | STORE_PICKUP
    private String pickupStore;       // Chi nhánh CellphoneS nhận máy
    private String paymentPlan;       // FULL | INSTALLMENT_0
    private Integer installmentMonths;// 0 | 3 | 6 | 12
    private String warrantyPackage;   // Gói bảo hành mở rộng VIP 1 đổi 1 / S24+ Rơi vỡ
    private BigDecimal warrantyFee;
    private String tradeInDevice;     // Máy cũ khách đăng ký thu đổi
    private BigDecimal tradeInEstimate;
    private String smemberTier;       // S-NEW | S-STUDENT | S-MEM | S-VIP
    private BigDecimal smemberDiscount;

    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private String voucherCode;
    private BigDecimal totalAmount;
    private String note;

    private Instant createdAt;
    private Instant updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    @PrePersist
    public void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        if (status == null) status = "PENDING";
        if (paymentMethod == null) paymentMethod = "COD";
        if (paymentStatus == null) paymentStatus = "UNPAID";
        if (deliveryType == null) deliveryType = "HOME_DELIVERY";
        if (paymentPlan == null) paymentPlan = "FULL";
        if (installmentMonths == null) installmentMonths = 0;
        if (warrantyFee == null) warrantyFee = BigDecimal.ZERO;
        if (tradeInEstimate == null) tradeInEstimate = BigDecimal.ZERO;
        if (smemberDiscount == null) smemberDiscount = BigDecimal.ZERO;
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = Instant.now();
    }
}
