package com.techie.microservices.order.service;

import com.techie.microservices.order.dto.VoucherDtos.VoucherRequest;
import com.techie.microservices.order.dto.VoucherDtos.VoucherValidateResponse;
import com.techie.microservices.order.model.Voucher;
import com.techie.microservices.order.repository.VoucherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class VoucherService {

    private final VoucherRepository voucherRepository;

    public List<Voucher> getVouchers(boolean activeOnly) {
        return activeOnly
                ? voucherRepository.findByActiveTrueOrderByIdAsc()
                : voucherRepository.findAll();
    }

    public VoucherValidateResponse validate(String code, BigDecimal subtotal) {
        BigDecimal safeSubtotal = subtotal == null ? BigDecimal.ZERO : subtotal;
        if (code == null || code.isBlank()) {
            return new VoucherValidateResponse(false, "", "", BigDecimal.ZERO, safeSubtotal, "Vui lòng nhập mã ưu đãi CellphoneS");
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        Voucher voucher = voucherRepository.findByCodeIgnoreCase(normalized).orElse(null);
        if (voucher == null) {
            return new VoucherValidateResponse(false, normalized, "", BigDecimal.ZERO, safeSubtotal, "Mã giảm giá không tồn tại");
        }
        if (!Boolean.TRUE.equals(voucher.getActive())) {
            return new VoucherValidateResponse(false, normalized, voucher.getDescription(), BigDecimal.ZERO, safeSubtotal, "Mã giảm giá đang tạm ngưng");
        }
        if (voucher.getExpiresAt() != null && voucher.getExpiresAt().isBefore(Instant.now())) {
            return new VoucherValidateResponse(false, normalized, voucher.getDescription(), BigDecimal.ZERO, safeSubtotal, "Mã giảm giá đã hết hạn");
        }
        int used = voucher.getUsedCount() == null ? 0 : voucher.getUsedCount();
        int limit = voucher.getUsageLimit() == null ? Integer.MAX_VALUE : voucher.getUsageLimit();
        if (used >= limit) {
            return new VoucherValidateResponse(false, normalized, voucher.getDescription(), BigDecimal.ZERO, safeSubtotal, "Mã giảm giá đã hết lượt sử dụng");
        }
        BigDecimal minOrder = voucher.getMinOrderAmount() == null ? BigDecimal.ZERO : voucher.getMinOrderAmount();
        if (safeSubtotal.compareTo(minOrder) < 0) {
            return new VoucherValidateResponse(
                    false,
                    normalized,
                    voucher.getDescription(),
                    BigDecimal.ZERO,
                    safeSubtotal,
                    "Đơn tối thiểu " + formatVnd(minOrder) + " mới áp dụng được mã " + normalized
            );
        }

        BigDecimal discount = computeDiscount(voucher, safeSubtotal);
        BigDecimal finalTotal = safeSubtotal.subtract(discount).max(BigDecimal.ZERO);
        return new VoucherValidateResponse(
                true,
                voucher.getCode(),
                voucher.getDescription(),
                discount,
                finalTotal,
                "Áp dụng mã " + voucher.getCode() + " thành công: Giảm ngay " + formatVnd(discount)
        );
    }

    @Transactional
    public BigDecimal consumeVoucherIfPresent(String code, BigDecimal subtotal) {
        if (code == null || code.isBlank()) {
            return BigDecimal.ZERO;
        }
        VoucherValidateResponse check = validate(code, subtotal);
        if (!check.valid()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, check.message());
        }
        Voucher voucher = voucherRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã giảm giá không hợp lệ"));
        voucher.setUsedCount((voucher.getUsedCount() == null ? 0 : voucher.getUsedCount()) + 1);
        voucherRepository.save(voucher);
        return check.discountAmount();
    }

    @Transactional
    public Voucher createVoucher(VoucherRequest request) {
        if (request.code() == null || request.code().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã voucher không được để trống");
        }
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (voucherRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã voucher " + code + " đã tồn tại");
        }
        Voucher voucher = Voucher.builder()
                .code(code)
                .description(request.description() != null ? request.description().trim() : "")
                .discountType("FIXED".equalsIgnoreCase(request.discountType()) ? "FIXED" : "PERCENT")
                .discountValue(request.discountValue() != null ? request.discountValue() : BigDecimal.ZERO)
                .minOrderAmount(request.minOrderAmount() != null ? request.minOrderAmount() : BigDecimal.ZERO)
                .maxDiscountAmount(request.maxDiscountAmount())
                .usageLimit(request.usageLimit() != null ? request.usageLimit() : 100)
                .usedCount(0)
                .active(request.active() == null || request.active())
                .expiresAt(request.expiresAt())
                .build();
        return voucherRepository.save(voucher);
    }

    @Transactional
    public Voucher updateVoucher(Long id, VoucherRequest request) {
        Voucher voucher = voucherRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy voucher"));
        if (request.code() != null && !request.code().isBlank()) {
            voucher.setCode(request.code().trim().toUpperCase(Locale.ROOT));
        }
        if (request.description() != null) {
            voucher.setDescription(request.description().trim());
        }
        if (request.discountType() != null) {
            voucher.setDiscountType("FIXED".equalsIgnoreCase(request.discountType()) ? "FIXED" : "PERCENT");
        }
        if (request.discountValue() != null) {
            voucher.setDiscountValue(request.discountValue());
        }
        if (request.minOrderAmount() != null) {
            voucher.setMinOrderAmount(request.minOrderAmount());
        }
        voucher.setMaxDiscountAmount(request.maxDiscountAmount());
        if (request.usageLimit() != null) {
            voucher.setUsageLimit(request.usageLimit());
        }
        if (request.active() != null) {
            voucher.setActive(request.active());
        }
        if (request.expiresAt() != null) {
            voucher.setExpiresAt(request.expiresAt());
        }
        return voucherRepository.save(voucher);
    }

    @Transactional
    public void deleteVoucher(Long id) {
        if (!voucherRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy voucher");
        }
        voucherRepository.deleteById(id);
    }

    private BigDecimal computeDiscount(Voucher voucher, BigDecimal subtotal) {
        BigDecimal val = voucher.getDiscountValue() == null ? BigDecimal.ZERO : voucher.getDiscountValue();
        BigDecimal discount;
        if ("PERCENT".equalsIgnoreCase(voucher.getDiscountType())) {
            discount = subtotal.multiply(val).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
            if (voucher.getMaxDiscountAmount() != null && discount.compareTo(voucher.getMaxDiscountAmount()) > 0) {
                discount = voucher.getMaxDiscountAmount();
            }
        } else {
            discount = val;
        }
        return discount.min(subtotal).setScale(0, RoundingMode.HALF_UP);
    }

    private String formatVnd(BigDecimal amount) {
        NumberFormat nf = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
        return nf.format(amount.setScale(0, RoundingMode.HALF_UP)) + "₫";
    }
}
