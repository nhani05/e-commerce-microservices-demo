package com.techie.microservices.product.service;

import com.techie.microservices.product.dto.ProductRequest;
import com.techie.microservices.product.dto.ProductResponse;
import com.techie.microservices.product.dto.ReviewRequest;
import com.techie.microservices.product.dto.ReviewResponse;
import com.techie.microservices.product.model.Product;
import com.techie.microservices.product.model.Review;
import com.techie.microservices.product.repository.ProductRepository;
import com.techie.microservices.product.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {
    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;

    private static final BigDecimal USD_THRESHOLD = new BigDecimal("100000");
    private static final BigDecimal USD_TO_VND_RATE = new BigDecimal("25000");

    public ProductResponse createProduct(ProductRequest request) {
        if (request.skuCode() == null || request.skuCode().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã SKU không được để trống");
        }
        String normalizedSku = request.skuCode().trim();
        Product existing = productRepository.findBySkuCode(normalizedSku).orElse(null);
        Product product = existing != null ? existing : new Product();

        applyRequestToProduct(product, request, normalizedSku);
        if (product.getCreatedAt() == null) {
            product.setCreatedAt(Instant.now());
        }
        if (product.getAverageRating() == null) {
            product.setAverageRating(0.0);
        }
        if (product.getReviewCount() == null) {
            product.setReviewCount(0);
        }

        productRepository.save(product);
        log.info("Product saved successfully: {}", product.getSkuCode());
        return toProductResponse(product);
    }

    public ProductResponse updateProduct(String id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));

        String normalizedSku = request.skuCode() != null && !request.skuCode().isBlank()
                ? request.skuCode().trim()
                : product.getSkuCode();

        productRepository.findBySkuCode(normalizedSku)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã SKU đã được sử dụng bởi sản phẩm khác");
                });

        applyRequestToProduct(product, request, normalizedSku);
        productRepository.save(product);
        log.info("Product updated successfully: {}", product.getId());
        return toProductResponse(product);
    }

    public void deleteProduct(String id) {
        if (!productRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm cần xóa");
        }
        reviewRepository.deleteByProductId(id);
        productRepository.deleteById(id);
        log.info("Product deleted: {}", id);
    }

    public ProductResponse getProductById(String id) {
        Product product = productRepository.findById(id)
                .orElseGet(() -> productRepository.findBySkuCode(id)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm")));
        return toProductResponse(product);
    }

    public ProductResponse getProductBySku(String skuCode) {
        Product product = productRepository.findBySkuCode(skuCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm với SKU: " + skuCode));
        return toProductResponse(product);
    }

    public List<ProductResponse> getAllProducts(
            String keyword,
            String brand,
            String ram,
            String storage,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean featured,
            Boolean flashSale,
            String sortBy
    ) {
        Comparator<Product> comparator = resolveSortComparator(sortBy);

        return productRepository.findAll()
                .stream()
                .filter(p -> matchesKeyword(p, keyword))
                .filter(p -> matchesExactIgnoreCase(p.getBrand(), brand))
                .filter(p -> matchesExactIgnoreCase(p.getRam(), ram))
                .filter(p -> matchesExactIgnoreCase(p.getStorage(), storage))
                .filter(p -> minPrice == null || (p.getPrice() != null && p.getPrice().compareTo(minPrice) >= 0))
                .filter(p -> maxPrice == null || (p.getPrice() != null && p.getPrice().compareTo(maxPrice) <= 0))
                .filter(p -> featured == null || Boolean.TRUE.equals(p.getFeatured()) == featured)
                .filter(p -> flashSale == null || Boolean.TRUE.equals(p.getFlashSale()) == flashSale)
                .sorted(comparator)
                .map(this::toProductResponse)
                .toList();
    }

    public List<ReviewResponse> getReviews(String productId) {
        return reviewRepository.findByProductIdOrderByCreatedAtDesc(productId)
                .stream()
                .map(this::toReviewResponse)
                .toList();
    }

    public ReviewResponse addReview(String productId, ReviewRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));

        int rating = request.rating() == null ? 5 : request.rating();
        if (rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số sao đánh giá phải từ 1 đến 5");
        }
        String comment = request.comment() == null ? "" : request.comment().trim();
        if (comment.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nội dung đánh giá không được để trống");
        }
        String customerName = (request.customerName() == null || request.customerName().isBlank())
                ? "Thành viên Smember"
                : request.customerName().trim();

        Review review = Review.builder()
                .productId(product.getId())
                .skuCode(product.getSkuCode())
                .customerName(customerName)
                .customerEmail(request.customerEmail() != null ? request.customerEmail().trim() : "")
                .rating(rating)
                .comment(comment)
                .createdAt(Instant.now())
                .build();

        reviewRepository.save(review);
        recalculateProductRating(product);
        return toReviewResponse(review);
    }

    public void deleteReview(String productId, String reviewId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        reviewRepository.deleteById(reviewId);
        recalculateProductRating(product);
    }

    public List<ProductResponse> seedSampleCatalog() {
        List<Product> samples = List.of(
                Product.builder()
                        .skuCode("iphone_16_promax_256_titan")
                        .name("iPhone 16 Pro Max 256GB | Chính hãng VN/A")
                        .brand("Apple")
                        .storage("256GB")
                        .ram("8GB")
                        .color("Titan Sa Mạc")
                        .price(new BigDecimal("33490000"))
                        .originalPrice(new BigDecimal("34990000"))
                        .screenSize("6.9\" Super Retina XDR OLED ProMotion 120Hz")
                        .chipset("Apple A18 Pro 6 nhân")
                        .camera("48MP Fusion + 48MP Ultra Wide + 12MP Tele 5x · Nút Camera Control")
                        .battery("4685 mAh · Sạc nhanh USB-C & MagSafe 25W")
                        .os("iOS 18")
                        .featured(true)
                        .flashSale(true)
                        .installmentZeroPercent(true)
                        .tradeInSubsidy(new BigDecimal("3000000"))
                        .smemberDiscount(new BigDecimal("335000"))
                        .warrantyMonths(12)
                        .promotions(List.of(
                                "Thu cũ lên đời trợ giá ngay đến 3.000.000₫",
                                "Giảm thêm 500.000₫ khi thanh toán qua thẻ tín dụng / VNPAY-QR",
                                "Trả góp 0% lãi suất, trả trước từ 0₫ qua thẻ tín dụng",
                                "Ưu đãi mua kèm củ sạc Apple 20W chính hãng giảm 30%"
                        ))
                        .description("Siêu phẩm Apple chính hãng VN/A mới nhất với màn hình 6.9 inch viền siêu mỏng, nút Camera Control chuyên nghiệp và hiệu năng Apple A18 Pro vượt trội.")
                        .build(),
                Product.builder()
                        .skuCode("iphone_15_pro_256_black")
                        .name("iPhone 15 Pro 256GB | Chính hãng VN/A")
                        .brand("Apple")
                        .storage("256GB")
                        .ram("8GB")
                        .color("Titan Đen")
                        .price(new BigDecimal("27990000"))
                        .originalPrice(new BigDecimal("30990000"))
                        .screenSize("6.1\" Super Retina XDR OLED 120Hz")
                        .chipset("Apple A17 Pro (3nm)")
                        .camera("48MP Chính + 12MP Siêu rộng + 12MP Tele 3x")
                        .battery("3274 mAh · Sạc nhanh USB-C 27W & MagSafe")
                        .os("iOS 17 / Hỗ trợ Apple Intelligence")
                        .featured(true)
                        .flashSale(true)
                        .installmentZeroPercent(true)
                        .tradeInSubsidy(new BigDecimal("2500000"))
                        .smemberDiscount(new BigDecimal("280000"))
                        .warrantyMonths(12)
                        .promotions(List.of(
                                "Trợ giá Thu cũ đổi mới lên tới 2.500.000₫",
                                "Học sinh - Sinh viên (S-Student) giảm thêm 300.000₫",
                                "Giảm 20% khi mua kèm gói bảo hành 1 đổi 1 VIP 12 tháng"
                        ))
                        .description("Khung viền Titan chuẩn hàng không vũ trụ siêu nhẹ, nút Action tiện lợi, chip A17 Pro chiến mượt game AAA và quay video ProRes Log.")
                        .build(),
                Product.builder()
                        .skuCode("galaxy_s24_ultra_512_gray")
                        .name("Samsung Galaxy S24 Ultra 12GB 512GB")
                        .brand("Samsung")
                        .storage("512GB")
                        .ram("12GB")
                        .color("Xám Titan")
                        .price(new BigDecimal("29990000"))
                        .originalPrice(new BigDecimal("33490000"))
                        .screenSize("6.8\" Dynamic AMOLED 2X QHD+ 120Hz Gorilla Armor")
                        .chipset("Snapdragon 8 Gen 3 for Galaxy")
                        .camera("200MP Chính + 50MP Tele 5x + 10MP Tele 3x + 12MP")
                        .battery("5000 mAh · Sạc siêu nhanh 45W")
                        .os("Android 14 · One UI 6.1 Galaxy AI Tiếng Việt")
                        .featured(true)
                        .flashSale(true)
                        .installmentZeroPercent(true)
                        .tradeInSubsidy(new BigDecimal("3000000"))
                        .smemberDiscount(new BigDecimal("300000"))
                        .warrantyMonths(12)
                        .promotions(List.of(
                                "Thu cũ đổi mới trợ giá 3.000.000₫ cho Samfan",
                                "Tặng ốp lưng chính hãng Samsung trị giá 790.000₫",
                                "Trả góp 0% qua Samsung Finance+ hoặc thẻ tín dụng 25 ngân hàng"
                        ))
                        .description("Quyền năng Galaxy AI phiên dịch trực tiếp cuộc gọi tiếng Việt, Khoanh tròn tìm kiếm, bút S Pen tích hợp và kính Gorilla Armor chống lóa 75%.")
                        .build(),
                Product.builder()
                        .skuCode("xiaomi_14_256_white")
                        .name("Xiaomi 14 5G (12GB - 256GB) Chính hãng")
                        .brand("Xiaomi")
                        .storage("256GB")
                        .ram("12GB")
                        .color("Trắng Ngọc")
                        .price(new BigDecimal("19490000"))
                        .originalPrice(new BigDecimal("22990000"))
                        .screenSize("6.36\" LTPO AMOLED 1.5K 120Hz 3000 nits")
                        .chipset("Snapdragon 8 Gen 3")
                        .camera("Hệ thống 3 ống kính Leica Summilux 50MP + 50MP + 50MP")
                        .battery("4610 mAh · Sạc HyperCharge 90W (tặng kèm củ sạc trong hộp)")
                        .os("Xiaomi HyperOS")
                        .featured(true)
                        .flashSale(true)
                        .installmentZeroPercent(true)
                        .tradeInSubsidy(new BigDecimal("2000000"))
                        .smemberDiscount(new BigDecimal("195000"))
                        .warrantyMonths(24)
                        .promotions(List.of(
                                "Đặc quyền bảo hành chính hãng 24 tháng + 6 tháng rơi vỡ màn hình",
                                "Thu cũ lên đời trợ giá 2.000.000₫",
                                "Tặng sẵn bộ sạc nhanh HyperCharge 90W chính hãng trong hộp"
                        ))
                        .description("Flagship nhỏ gọn tinh tế, thấu kính quang học Leica Summilux danh tiếng tái tạo màu ảnh đầy chất nghệ thuật cùng sạc 90W đầy pin sau 31 phút.")
                        .build(),
                Product.builder()
                        .skuCode("oppo_find_x7_256_blue")
                        .name("OPPO Find X7 5G 12GB 256GB")
                        .brand("OPPO")
                        .storage("256GB")
                        .ram("12GB")
                        .color("Xanh Đại Dương")
                        .price(new BigDecimal("18990000"))
                        .originalPrice(new BigDecimal("21490000"))
                        .screenSize("6.78\" LTPO AMOLED 120Hz ProXDR 4500 nits")
                        .chipset("MediaTek Dimensity 9300")
                        .camera("50MP Hasselblad + 64MP Tele tiềm vọng OIS + 50MP Góc rộng")
                        .battery("5000 mAh · Sạc SuperVOOC 100W")
                        .os("ColorOS 14 (Android 14)")
                        .featured(false)
                        .flashSale(false)
                        .installmentZeroPercent(true)
                        .tradeInSubsidy(new BigDecimal("1500000"))
                        .smemberDiscount(new BigDecimal("190000"))
                        .warrantyMonths(12)
                        .promotions(List.of(
                                "Trợ giá thu cũ đổi mới 1.500.000₫",
                                "Trả góp 0% lãi suất kỳ hạn 6 - 12 tháng",
                                "Giảm 50% tai nghe OPPO Enco Air3 khi mua kèm máy"
                        ))
                        .description("Chế độ chân dung Hasselblad xóa phông chuẩn máy ảnh chuyên nghiệp, chip đầu bảng Dimensity 9300 và sạc siêu tốc SuperVOOC 100W.")
                        .build(),
                Product.builder()
                        .skuCode("iphone_15_128_pink")
                        .name("iPhone 15 128GB | Chính hãng VN/A")
                        .brand("Apple")
                        .storage("128GB")
                        .ram("6GB")
                        .color("Hồng Pastel")
                        .price(new BigDecimal("19290000"))
                        .originalPrice(new BigDecimal("22990000"))
                        .screenSize("6.1\" Super Retina XDR OLED · Dynamic Island")
                        .chipset("Apple A16 Bionic")
                        .camera("48MP Chính (Zoom quang 2x) + 12MP Góc siêu rộng")
                        .battery("3349 mAh · Cổng sạc USB-C & MagSafe")
                        .os("iOS 17")
                        .featured(true)
                        .flashSale(false)
                        .installmentZeroPercent(true)
                        .tradeInSubsidy(new BigDecimal("2000000"))
                        .smemberDiscount(new BigDecimal("193000"))
                        .warrantyMonths(12)
                        .promotions(List.of(
                                "Thu cũ lên đời trợ giá 2.000.000₫",
                                "Ưu đãi S-Student giảm thêm 300.000₫ cho Học sinh - Sinh viên",
                                "Tặng voucher 200.000₫ mua ốp lưng MagSafe"
                        ))
                        .description("Mặt lưng kính pha màu nhám sang trọng chống bám vân tay, màn hình Dynamic Island thông minh và camera chính nâng cấp 48MP cực sắc nét.")
                        .build(),
                Product.builder()
                        .skuCode("galaxy_z_flip6_256_mint")
                        .name("Samsung Galaxy Z Flip6 12GB 256GB")
                        .brand("Samsung")
                        .storage("256GB")
                        .ram("12GB")
                        .color("Xanh Mint")
                        .price(new BigDecimal("23990000"))
                        .originalPrice(new BigDecimal("28990000"))
                        .screenSize("Chính 6.7\" AMOLED 120Hz + Màn ngoài 3.4\" FlexWindow")
                        .chipset("Snapdragon 8 Gen 3 for Galaxy")
                        .camera("50MP FlexCam AI Tự động căn khung + 12MP Siêu rộng")
                        .battery("4000 mAh · Sạc nhanh 25W")
                        .os("Android 14 · Galaxy AI")
                        .featured(true)
                        .flashSale(true)
                        .installmentZeroPercent(true)
                        .tradeInSubsidy(new BigDecimal("2500000"))
                        .smemberDiscount(new BigDecimal("240000"))
                        .warrantyMonths(12)
                        .promotions(List.of(
                                "Tặng gói Samsung Care+ 1 năm bảo vệ rơi vỡ, vào nước",
                                "Thu cũ lên đời trợ giá 2.500.000₫",
                                "Miễn phí 2 lần dán màn hình gập chính hãng tại trung tâm Samsung"
                        ))
                        .description("Biểu tượng thời trang gập mở linh hoạt, màn hình ngoài FlexWindow trả lời tin nhắn bằng AI, nâng cấp tản nhiệt buồng hơi và camera 50MP.")
                        .build(),
                Product.builder()
                        .skuCode("xiaomi_redmi_note_13_pro_256_purple")
                        .name("Xiaomi Redmi Note 13 Pro 5G 8GB 256GB")
                        .brand("Xiaomi")
                        .storage("256GB")
                        .ram("8GB")
                        .color("Tím Cực Quang")
                        .price(new BigDecimal("8490000"))
                        .originalPrice(new BigDecimal("9490000"))
                        .screenSize("6.67\" AMOLED 1.5K 120Hz · Kính Gorilla Glass Victus")
                        .chipset("Snapdragon 7s Gen 2 5G")
                        .camera("200MP OIS Chống rung quang học + 8MP + 2MP")
                        .battery("5100 mAh · Sạc nhanh Turbo 67W")
                        .os("Xiaomi HyperOS")
                        .featured(false)
                        .flashSale(true)
                        .installmentZeroPercent(true)
                        .tradeInSubsidy(new BigDecimal("1000000"))
                        .smemberDiscount(new BigDecimal("85000"))
                        .warrantyMonths(18)
                        .promotions(List.of(
                                "Bảo hành chính hãng lên đến 18 tháng toàn quốc",
                                "Trả góp 0% trả trước chỉ từ 1.690.000₫",
                                "S-Student giảm thêm 200.000₫"
                        ))
                        .description("Ông vua phân khúc tầm trung tại CellphoneS với camera 200MP OIS, màn hình 1.5K viền siêu mỏng và viên pin 5100mAh kèm củ sạc 67W.")
                        .build(),
                Product.builder()
                        .skuCode("oppo_reno12_5g_256_silver")
                        .name("OPPO Reno12 5G 12GB 256GB Chính hãng")
                        .brand("OPPO")
                        .storage("256GB")
                        .ram("12GB")
                        .color("Bạc Vũ Trụ")
                        .price(new BigDecimal("11990000"))
                        .originalPrice(new BigDecimal("12990000"))
                        .screenSize("6.7\" AMOLED Cong 3D 120Hz · Cảm ứng kháng nước")
                        .chipset("MediaTek Dimensity 7300-Energy 5G")
                        .camera("50MP Sony LYT-600 OIS · Xóa vật thể AI Studio")
                        .battery("5000 mAh · Sạc siêu nhanh SuperVOOC 80W")
                        .os("ColorOS 14.1 · OPPO AI")
                        .featured(false)
                        .flashSale(false)
                        .installmentZeroPercent(true)
                        .tradeInSubsidy(new BigDecimal("1200000"))
                        .smemberDiscount(new BigDecimal("120000"))
                        .warrantyMonths(12)
                        .promotions(List.of(
                                "Chuyên gia chân dung AI: Tặng loa Bluetooth Olike trị giá 690.000₫",
                                "Thu cũ đổi mới trợ giá ngay 1.200.000₫",
                                "Trả góp 0% lãi suất, duyệt hồ sơ 15 phút"
                        ))
                        .description("Chuyên gia chân dung AI thế hệ mới với tính năng Xóa vật thể AI 2.0, tách nền thông minh, thiết kế dòng chảy bạc siêu mỏng nhẹ 177g.")
                        .build(),
                Product.builder()
                        .skuCode("pixel_8_128_hazel")
                        .name("Google Pixel 8 5G 8GB 128GB")
                        .brand("Google")
                        .storage("128GB")
                        .ram("8GB")
                        .color("Xám Hazel")
                        .price(new BigDecimal("14990000"))
                        .originalPrice(new BigDecimal("16990000"))
                        .screenSize("6.2\" Actua OLED 120Hz 2000 nits")
                        .chipset("Google Tensor G3 + Titan M2")
                        .camera("50MP Octa PD + 12MP Macro/Ultrawide · Magic Editor")
                        .battery("4575 mAh · Sạc nhanh 27W & Sạc không dây")
                        .os("Android 14 thuần Google (7 năm cập nhật)")
                        .featured(false)
                        .flashSale(false)
                        .installmentZeroPercent(true)
                        .tradeInSubsidy(new BigDecimal("1000000"))
                        .smemberDiscount(new BigDecimal("150000"))
                        .warrantyMonths(12)
                        .promotions(List.of(
                                "Tặng 3 tháng Google One AI Premium 2TB",
                                "Hỗ trợ đăng ký nhận thông báo khi hàng về chi nhánh"
                        ))
                        .description("Trải nghiệm Android nguyên bản mượt mà nhất, nhiếp ảnh điện toán Magic Editor và cam kết cập nhật Android lớn suốt 7 năm.")
                        .build()
        );

        for (int i = 0; i < samples.size(); i++) {
            Product sample = samples.get(i);
            Product existing = productRepository.findBySkuCode(sample.getSkuCode()).orElse(null);
            if (existing == null) {
                sample.setCreatedAt(Instant.now().minusSeconds((samples.size() - i) * 3600L));
                sample.setAverageRating(0.0);
                sample.setReviewCount(0);
                Product saved = productRepository.save(sample);
                seedInitialReviewsForSample(saved);
            } else {
                boolean updated = upgradeExistingSampleToCellphonesVnd(existing, sample);
                if (updated) {
                    productRepository.save(existing);
                }
                if (existing.getReviewCount() == null || existing.getReviewCount() == 0) {
                    seedInitialReviewsForSample(existing);
                }
            }
        }

        // Convert any custom user-created product that still had legacy USD (< 100,000) to VNĐ
        for (Product p : productRepository.findAll()) {
            if (p.getPrice() != null && p.getPrice().compareTo(USD_THRESHOLD) < 0 && p.getPrice().compareTo(BigDecimal.ZERO) > 0) {
                p.setPrice(p.getPrice().multiply(USD_TO_VND_RATE));
                if (p.getOriginalPrice() != null && p.getOriginalPrice().compareTo(USD_THRESHOLD) < 0) {
                    p.setOriginalPrice(p.getOriginalPrice().multiply(USD_TO_VND_RATE));
                }
                if (p.getInstallmentZeroPercent() == null) {
                    p.setInstallmentZeroPercent(true);
                }
                productRepository.save(p);
            }
        }

        return getAllProducts(null, null, null, null, null, null, null, null, null);
    }

    private boolean upgradeExistingSampleToCellphonesVnd(Product existing, Product sample) {
        boolean changed = false;
        if (existing.getPrice() == null || existing.getPrice().compareTo(USD_THRESHOLD) < 0) {
            existing.setPrice(sample.getPrice());
            existing.setOriginalPrice(sample.getOriginalPrice());
            existing.setName(sample.getName());
            existing.setDescription(sample.getDescription());
            changed = true;
        }
        if (existing.getOriginalPrice() == null) {
            existing.setOriginalPrice(sample.getOriginalPrice());
            changed = true;
        }
        if (isBlank(existing.getScreenSize())) { existing.setScreenSize(sample.getScreenSize()); changed = true; }
        if (isBlank(existing.getChipset())) { existing.setChipset(sample.getChipset()); changed = true; }
        if (isBlank(existing.getCamera())) { existing.setCamera(sample.getCamera()); changed = true; }
        if (isBlank(existing.getBattery())) { existing.setBattery(sample.getBattery()); changed = true; }
        if (isBlank(existing.getOs())) { existing.setOs(sample.getOs()); changed = true; }
        if (existing.getFeatured() == null) { existing.setFeatured(sample.getFeatured()); changed = true; }
        if (existing.getFlashSale() == null) { existing.setFlashSale(sample.getFlashSale()); changed = true; }
        if (existing.getInstallmentZeroPercent() == null) { existing.setInstallmentZeroPercent(true); changed = true; }
        if (existing.getTradeInSubsidy() == null) { existing.setTradeInSubsidy(sample.getTradeInSubsidy()); changed = true; }
        if (existing.getSmemberDiscount() == null) { existing.setSmemberDiscount(sample.getSmemberDiscount()); changed = true; }
        if (existing.getWarrantyMonths() == null) { existing.setWarrantyMonths(sample.getWarrantyMonths()); changed = true; }
        if (existing.getPromotions() == null || existing.getPromotions().isEmpty()) {
            existing.setPromotions(sample.getPromotions());
            changed = true;
        }
        if (existing.getCreatedAt() == null) { existing.setCreatedAt(Instant.now()); changed = true; }
        return changed;
    }

    private void seedInitialReviewsForSample(Product product) {
        if (!reviewRepository.findByProductIdOrderByCreatedAtDesc(product.getId()).isEmpty()) {
            recalculateProductRating(product);
            return;
        }
        switch (product.getSkuCode()) {
            case "iphone_16_promax_256_titan" -> {
                saveSeedReview(product, "Nguyễn Hoàng Minh", "minh.nguyen@example.com", 5,
                        "Màu Titan Sa Mạc ngoài đời cực sang, màn 6.9 inch viền mỏng dã man. Nhận máy tại CellphoneS Nguyễn Thái Học nhân viên hỗ trợ bóc seal kích hoạt rất nhiệt tình!");
                saveSeedReview(product, "Trần Thanh Tùng", "tung.tran@example.com", 5,
                        "Thu cũ từ 14 Pro Max lên đời được trợ giá thêm 3 triệu thủ tục chỉ 20 phút, pin trâu hơn hẳn.");
            }
            case "iphone_15_pro_256_black" -> {
                saveSeedReview(product, "Nguyễn Minh", "minh.nguyen@example.com", 5,
                        "Khung titan cầm nhẹ tay, màn 120Hz siêu mượt, giao nhanh 2h nội thành đúng hẹn!");
                saveSeedReview(product, "Trần Hương Lan", "lan.tran@example.com", 5,
                        "Hàng chính hãng VN/A nguyên seal, Smember được giảm thêm gần 300k rất ưng.");
            }
            case "galaxy_s24_ultra_512_gray" -> {
                saveSeedReview(product, "Lê Hoàng Nam", "nam.le@example.com", 5,
                        "Màn chống chói Gorilla Armor dùng ngoài nắng cực rõ, Galaxy AI dịch tiếng Việt mượt.");
                saveSeedReview(product, "Phạm Thu Hà", "ha.pham@example.com", 5,
                        "Camera zoom 5x - 10x đi xem concert chụp thần tượng nét căng, pin 5000mAh dùng sang ngày thứ 2.");
            }
            default -> saveSeedReview(product, "Thành viên Smember", "smember@cellphones.vn", 5,
                    "Máy chính hãng nguyên hộp, nhân viên tư vấn gói trả góp 0% nhanh gọn, giá tốt nhất thị trường.");
        }
        recalculateProductRating(product);
    }

    private void saveSeedReview(Product product, String name, String email, int rating, String comment) {
        reviewRepository.save(Review.builder()
                .productId(product.getId())
                .skuCode(product.getSkuCode())
                .customerName(name)
                .customerEmail(email)
                .rating(rating)
                .comment(comment)
                .createdAt(Instant.now().minusSeconds((long) (Math.random() * 86400 * 5)))
                .build());
    }

    private void recalculateProductRating(Product product) {
        List<Review> reviews = reviewRepository.findByProductIdOrderByCreatedAtDesc(product.getId());
        int count = reviews.size();
        double avg = count == 0
                ? 0.0
                : BigDecimal.valueOf(reviews.stream().mapToInt(Review::getRating).average().orElse(0.0))
                        .setScale(1, RoundingMode.HALF_UP)
                        .doubleValue();
        product.setReviewCount(count);
        product.setAverageRating(avg);
        productRepository.save(product);
    }

    private void applyRequestToProduct(Product product, ProductRequest request, String normalizedSku) {
        product.setName(request.name() != null ? request.name().trim() : "");
        product.setDescription(request.description() != null ? request.description().trim() : "");
        product.setSkuCode(normalizedSku);
        product.setPrice(request.price() != null ? request.price() : BigDecimal.ZERO);
        product.setOriginalPrice(request.originalPrice());
        product.setBrand(request.brand() != null ? request.brand().trim() : "");
        product.setStorage(request.storage() != null ? request.storage().trim() : "");
        product.setRam(request.ram() != null ? request.ram().trim() : "");
        product.setColor(request.color() != null ? request.color().trim() : "");
        product.setImageUrl(request.imageUrl() != null ? request.imageUrl().trim() : "");
        product.setScreenSize(request.screenSize() != null ? request.screenSize().trim() : "");
        product.setChipset(request.chipset() != null ? request.chipset().trim() : "");
        product.setBattery(request.battery() != null ? request.battery().trim() : "");
        product.setCamera(request.camera() != null ? request.camera().trim() : "");
        product.setOs(request.os() != null ? request.os().trim() : "");
        product.setFeatured(Boolean.TRUE.equals(request.featured()));
        product.setFlashSale(Boolean.TRUE.equals(request.flashSale()));
        product.setInstallmentZeroPercent(request.installmentZeroPercent() == null || request.installmentZeroPercent());
        product.setTradeInSubsidy(request.tradeInSubsidy() != null ? request.tradeInSubsidy() : new BigDecimal("1500000"));
        product.setSmemberDiscount(request.smemberDiscount() != null ? request.smemberDiscount() : new BigDecimal("150000"));
        product.setWarrantyMonths(request.warrantyMonths() != null ? request.warrantyMonths() : 12);
        if (request.promotions() != null && !request.promotions().isEmpty()) {
            product.setPromotions(request.promotions());
        } else if (product.getPromotions() == null || product.getPromotions().isEmpty()) {
            product.setPromotions(List.of(
                    "Trả góp 0% lãi suất qua thẻ tín dụng hoặc công ty tài chính",
                    "Smember giảm thêm đến 1% giá trị máy",
                    "Giao nhanh 2 giờ miễn phí nội thành hoặc nhận tại cửa hàng"
            ));
        }
    }

    private boolean matchesKeyword(Product p, String keyword) {
        if (isBlank(keyword)) return true;
        String q = keyword.trim().toLowerCase(Locale.ROOT);
        return containsIgnoreCase(p.getName(), q)
                || containsIgnoreCase(p.getBrand(), q)
                || containsIgnoreCase(p.getSkuCode(), q)
                || containsIgnoreCase(p.getChipset(), q)
                || containsIgnoreCase(p.getDescription(), q)
                || containsIgnoreCase(p.getColor(), q);
    }

    private boolean containsIgnoreCase(String value, String loweredQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(loweredQuery);
    }

    private boolean matchesExactIgnoreCase(String value, String filter) {
        if (isBlank(filter) || "ALL".equalsIgnoreCase(filter.trim())) return true;
        return value != null && value.trim().equalsIgnoreCase(filter.trim());
    }

    private Comparator<Product> resolveSortComparator(String sortBy) {
        if (isBlank(sortBy)) {
            return Comparator.comparing((Product p) -> !Boolean.TRUE.equals(p.getFeatured()))
                    .thenComparing(p -> p.getCreatedAt() != null ? p.getCreatedAt() : Instant.EPOCH, Comparator.reverseOrder());
        }
        return switch (sortBy.trim().toLowerCase(Locale.ROOT)) {
            case "price_asc" -> Comparator.comparing(p -> p.getPrice() != null ? p.getPrice() : BigDecimal.ZERO);
            case "price_desc" -> Comparator.comparing((Product p) -> p.getPrice() != null ? p.getPrice() : BigDecimal.ZERO).reversed();
            case "rating_desc" -> Comparator.comparing((Product p) -> p.getAverageRating() != null ? p.getAverageRating() : 0.0).reversed()
                    .thenComparing((Product p) -> p.getReviewCount() != null ? p.getReviewCount() : 0, Comparator.reverseOrder());
            case "hot_sale" -> Comparator.comparing((Product p) -> !Boolean.TRUE.equals(p.getFlashSale()))
                    .thenComparing((Product p) -> p.getPrice() != null ? p.getPrice() : BigDecimal.ZERO, Comparator.reverseOrder());
            case "newest" -> Comparator.comparing((Product p) -> p.getCreatedAt() != null ? p.getCreatedAt() : Instant.EPOCH).reversed();
            default -> Comparator.comparing((Product p) -> !Boolean.TRUE.equals(p.getFeatured()));
        };
    }

    private boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    private ProductResponse toProductResponse(Product p) {
        return new ProductResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getSkuCode(),
                p.getPrice(),
                p.getOriginalPrice(),
                p.getBrand(),
                p.getStorage(),
                p.getRam(),
                p.getColor(),
                p.getImageUrl(),
                p.getScreenSize(),
                p.getChipset(),
                p.getBattery(),
                p.getCamera(),
                p.getOs(),
                Boolean.TRUE.equals(p.getFeatured()),
                Boolean.TRUE.equals(p.getFlashSale()),
                p.getInstallmentZeroPercent() == null || p.getInstallmentZeroPercent(),
                p.getTradeInSubsidy() != null ? p.getTradeInSubsidy() : new BigDecimal("1500000"),
                p.getSmemberDiscount() != null ? p.getSmemberDiscount() : new BigDecimal("150000"),
                p.getWarrantyMonths() != null ? p.getWarrantyMonths() : 12,
                p.getPromotions() != null ? p.getPromotions() : List.of(),
                p.getAverageRating() != null ? p.getAverageRating() : 0.0,
                p.getReviewCount() != null ? p.getReviewCount() : 0,
                p.getCreatedAt()
        );
    }

    private ReviewResponse toReviewResponse(Review r) {
        return new ReviewResponse(
                r.getId(),
                r.getProductId(),
                r.getSkuCode(),
                r.getCustomerName(),
                r.getCustomerEmail(),
                r.getRating(),
                r.getComment(),
                r.getCreatedAt()
        );
    }
}
