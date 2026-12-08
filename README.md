# CellphoneS Clone – Hệ thống Bán lẻ Điện thoại Microservices (Spring Boot 3 + Angular 18)

Ứng dụng thương mại điện tử bán điện thoại được thiết kế với **giao diện và nghiệp vụ chuẩn CellphoneS** (`#D70018`, tiền tệ `VNĐ`), vận hành trên kiến trúc **Microservices** gồm **Spring Boot 3 (Java 21)**, **Spring Cloud Gateway MVC**, **MongoDB**, **MySQL + Flyway**, **Apache Kafka + Avro Schema Registry**, **Mailpit** và **Angular 18**.

---

## 1. Giao diện & Nghiệp vụ đặc trưng chuẩn CellphoneS

### Giao diện Cửa hàng & Trải nghiệm Mua sắm
- **Header đỏ `#D70018` chuẩn CellphoneS**: Chọn tỉnh/thành xem giá & tồn kho chi nhánh (`TP. Hồ Chí Minh`, `Hà Nội`, `Đà Nẵng`), thanh tìm kiếm gợi ý từ khóa Hot, tổng đài `1800.2097`, tra cứu đơn hàng, giỏ hàng trượt, thẻ hội viên **Smember** và nút gạt 1-click **`Khách / Admin`**.
- **Trang chủ 3 cột + Hot Sale Đếm ngược**:
  - Mega Menu danh mục bên trái + Slider Banner 4 tab tự động chuyển + 3 thẻ ưu đãi bên phải.
  - Khung **🔥 HOT SALE CUỐI TUẦN** có đồng hồ đếm ngược thời gian thực (`Giờ : Phút : Giây`) và thanh tiến độ suất bán.
  - Bộ lọc tiêu chí theo khoảng giá triệu đồng (`Dưới 10 triệu`, `10 – 20 triệu`, `20 – 30 triệu`, `Trên 30 triệu`), RAM, Bộ nhớ, Sẵn hàng tại chi nhánh, Yêu thích (♥).
- **Thanh So sánh Điện thoại nổi dưới đáy**: Chọn tối đa 3 mẫu máy để mở bảng đối chiếu song song cấu hình, giá bán, mức giảm Smember và trợ giá Thu cũ lên đời.

### Nghiệp vụ Trang Chi tiết & Đặt hàng 2 Bước (`1. Thông tin` → `2. Thanh toán`)
- **Công cụ Định giá Thu cũ Đổi mới (Trade-in)**: Chọn dòng máy cũ + tình trạng ngoại hình (Loại 1 / Loại 2 / Loại 3) → tự động cộng **Trợ giá lên đời của CellphoneS (lên tới 3.000.000₫)**, tính số tiền bù chênh lệch và đính kèm yêu cầu thẩm định thu cũ vào đơn hàng.
- **Bảng tính & Đặt mua Trả góp 0%**: Tùy chọn mức trả trước (`0% / 20% / 30% / 50%`), tính tiền góp hàng tháng cho kỳ hạn **3 / 6 / 12 tháng** và đặt đơn theo diện **Trả góp 0% lãi suất**.
- **Gói Bảo hành Mở rộng VIP**: Chọn mua kèm gói **Bảo hành 1 đổi 1 VIP 12 tháng (+990.000₫)** hoặc **Bảo hành Rơi vỡ - Ngấm nước S24+ (+1.490.000₫)** cộng trực tiếp vào đơn.
- **Nhận tại Cửa hàng hoặc Giao nhanh 2H**: Tùy chọn giữ máy tại chi nhánh CellphoneS cụ thể (Nguyễn Thái Học Q.1, Thái Hà Hà Nội, Nguyễn Văn Linh Đà Nẵng...) hoặc **Giao nhanh 2 giờ nội thành miễn phí**.
- **Đặc quyền Hội viên Smember & S-Student**: Tự động chiết khấu thêm trên đơn hàng theo hạng thành viên:
  - `S-VIP`: Giảm thêm **1%** (tối đa `500.000₫`)
  - `S-STUDENT` (HSSV): Giảm thêm **0.8%** (tối đa `350.000₫`)
  - `S-MEM`: Giảm thêm **0.5%** (tối đa `250.000₫`)

### Trung tâm Quản trị Hệ thống (`/admin`)
1. **Thống kê & Doanh thu VNĐ**: Tổng doanh thu, giá trị đơn trung bình, tồn kho chi nhánh, cảnh báo mã sắp hết kho, biểu đồ tiến độ đơn và Top điện thoại bán chạy.
2. **Sản phẩm & Tồn kho**: Thêm/Sửa/Xóa điện thoại kèm chính sách CellphoneS (cờ `HOT SALE`, `Trả góp 0%`, mức trợ giá `Thu cũ`, mức giảm `Smember`, danh sách quà khuyến mãi) và chỉnh sửa số lượng tồn kho trực tiếp.
3. **Duyệt & Xuất kho Đơn hàng**: Xác nhận giữ máy → Xuất kho giao nhanh 2H → Hoàn tất thu tiền, hoặc Hủy đơn (tự động hoàn lại số lượng máy vào `inventory-service`).
4. **Quản lý Mã giảm giá VNĐ**: Tạo/Bật/Tắt/Xóa voucher giảm tiền mặt hoặc `%`.

---

## 2. Dữ liệu mẫu VNĐ tích hợp sẵn

- **10 dòng điện thoại chính hãng**: `iPhone 16 Pro Max 256GB VN/A`, `iPhone 15 Pro 256GB VN/A`, `Samsung Galaxy S24 Ultra 512GB`, `Xiaomi 14 5G`, `Samsung Galaxy Z Flip6`, `iPhone 15 128GB`, `OPPO Find X7`, `OPPO Reno12 5G`, `Redmi Note 13 Pro 5G` và `Google Pixel 8` (tồn kho = 0 để test hết hàng).
- **4 mã Voucher CellphoneS**:
  - `CPS500K`: Giảm ngay `500.000₫` cho đơn từ `10.000.000₫`
  - `SMEMBER1TR`: Giảm `1.000.000₫` cho đơn từ `22.000.000₫`
  - `HSSV300K`: Ưu đãi S-Student giảm `300.000₫` cho đơn từ `5.000.000₫`
  - `SUPER5`: Giảm `5%` (tối đa `1.500.000₫`) cho đơn từ `15.000.000₫`
- **3 tài khoản chuyển nhanh 1-Click**:
  - `minh.nguyen@example.com` (Hạng `S-VIP`, MK: `123456`)
  - `lan.tran@example.com` (Hạng `S-STUDENT`, MK: `123456`)
  - `admin@northstar.vn` (Quản trị viên `ADMIN`, MK: `admin123`)

---

## 3. Lệnh Build & Cập nhật Container Docker

```bash
# 1. Đóng gói JAR mới nhất cho 5 backend microservices
mvn -B -ntp -Dmaven.test.skip=true clean package

# 2. Rebuild & khởi động lại toàn bộ container
docker compose -f docker-compose.yml up -d --build --force-recreate
```

Truy cập:
- **Website CellphoneS & Trang Admin**: `http://localhost:4200`
- **Hộp thư xác nhận đơn hàng (Mailpit)**: `http://localhost:8025`
- **Swagger OpenAPI v2.0.0**: `http://localhost:9000/swagger-ui.html`
