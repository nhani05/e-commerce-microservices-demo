# Phone Shop – Microservices với Spring Boot

Cửa hàng bán điện thoại xây dựng theo kiến trúc microservices (Spring Boot + Angular).

## Demo MVP (khuyến nghị)

Dùng stack nhỏ chạy trên máy cá nhân để học các khái niệm microservices chính mà không cần cài Kubernetes, Keycloak hay bộ giám sát trước.

### Stack demo gồm

- API Gateway cổng `9000` là điểm vào duy nhất; xác thực được cố ý tắt trong profile `mvp`.
- Product Service cổng `8080`, lưu sản phẩm trong MongoDB.
- Order Service cổng `8081`, lưu đơn hàng trong MySQL riêng và gọi HTTP đồng bộ sang Inventory Service.
- Inventory Service cổng `8082`, dùng database MySQL riêng.
- Kafka + Schema Registry cho sự kiện bất đồng bộ `order-placed`; Notification Service nhận sự kiện và gửi email demo tới Mailpit.
- Giao diện Angular cổng `4200`, giao diện Mailpit cổng `8025`; xem quá trình nhận sự kiện bằng `docker compose -f docker-compose.yml logs -f notification-service`.

Hai service dùng SQL có database riêng trên cùng một MySQL server để demo nhẹ. Mỗi service sở hữu schema của mình; khi triển khai thật có thể dùng instance riêng.

### Dịch vụ và cổng

Stack MVP được định nghĩa trong `docker-compose.yml`. Cổng ở cột **Host** được mở ra máy của bạn; cổng chỉ nội bộ thì các container khác truy cập bằng tên service trong Compose.

| Service | Cổng | Truy cập từ host | Mục đích |
| --- | --- | --- | --- |
| `frontend` | container `80` | `4200` | Cửa hàng Angular: `http://localhost:4200` |
| `api-gateway` | `9000` | `9000` | Điểm vào API và Swagger UI: `http://localhost:9000/swagger-ui.html` |
| `product-service` | `8080` | `8080` | API sản phẩm và Swagger UI |
| `order-service` | `8081` | `8081` | API đơn hàng và Swagger UI |
| `inventory-service` | `8082` | `8082` | API tồn kho và Swagger UI |
| `notification-service` | Không có | Không mở | Consumer sự kiện Kafka, không có HTTP endpoint |
| `mongodb` | `27017` | Chỉ nội bộ | Database sản phẩm |
| `mysql` | `3306` | Chỉ nội bộ | Database đơn hàng và tồn kho |
| `zookeeper` | `2181` | Chỉ nội bộ | Điều phối Kafka |
| `broker` | `29092`, `9092` | Không mở | Kafka listener; các service kết nối `broker:29092` |
| `schema-registry` | `8081` | Chỉ nội bộ | Schema Registry cho Avro |
| `mailpit` | UI `8025`, SMTP `1025` | UI `8025`; SMTP chỉ nội bộ | Xem email demo tại `http://localhost:8025`; Notification Service gửi tới `mailpit:1025` |

Các service tùy chọn (Kafka UI `8086`, Keycloak `8181`, Loki `3100`, Prometheus `9090`, Tempo `3110`/`9411`, Grafana `3000`) nằm trong cùng file và chỉ chạy khi thêm `--profile full`: `docker compose --profile full up --build`.

### Khởi động

Yêu cầu: Java 21, Maven, Docker kèm Compose plugin. Maven build năm service một lần; Docker sau đó đóng gói file jar thành image runtime nhỏ.

```shell
mvn -B -ntp -Dmaven.test.skip=true package
docker compose -f docker-compose.yml up --build
```

Mở `http://localhost:4200` để vào cửa hàng, `http://localhost:8025` để xem email đã gửi, `http://localhost:9000/swagger-ui.html` để xem tài liệu API. Với database mới, bấm **Nạp 4 điện thoại mẫu** trong cửa hàng; các SKU mẫu này đã có sẵn bản ghi tồn kho. Dừng stack bằng `Ctrl+C`, rồi chạy `docker compose -f docker-compose.yml down`. Dữ liệu demo nằm trong named volume; `docker compose -f docker-compose.yml down -v` sẽ xóa dữ liệu đó.

Tồn kho mẫu: `iphone_15_pro_256_black` (50), `galaxy_s24_ultra_512_gray` (30), `xiaomi_14_256_white` (40), `oppo_find_x7_256_blue` (25), `pixel_8_128_hazel` (0, để thử hết hàng); các SKU cũ `iphone_15`, `pixel_8`, `galaxy_24`, `oneplus_12` (100 mỗi loại) vẫn còn.

### Thử API bằng Swagger UI

Mở `http://localhost:9000/swagger-ui.html`. Dùng ô chọn API để chuyển giữa Product, Order và Inventory Service. Mở một thao tác, chọn **Try it out**, nhập tham số hoặc request body cần thiết, rồi chọn **Execute**. Request đi qua API Gateway, và profile `mvp` không yêu cầu token Keycloak.

Giao diện tài liệu có `GET` và `POST /api/product`, `GET` và `POST /api/order`, `GET /api/inventory`. Với đơn hàng, dùng SKU đã có tồn kho như `iphone_15`; request đặt hàng cần thêm giá, số lượng, email và tên người mua. Các OpenAPI spec tương tự có tại `/aggregate/product-service/v3/api-docs`, `/aggregate/order-service/v3/api-docs` và `/aggregate/inventory-service/v3/api-docs` trên cổng `9000`.

### Thử luồng đặt hàng

Kiểm tra tồn kho của SKU mẫu:

```shell
curl "http://localhost:9000/api/inventory?skuCode=iphone_15&quantity=2"
```

Tạo sản phẩm trong MongoDB:

```shell
curl -X POST http://localhost:9000/api/product \
  -H 'Content-Type: application/json' \
  -d '{"name":"iPhone 15","description":"Sản phẩm demo MVP","skuCode":"iphone_15","price":999.00,"brand":"Apple","storage":"128GB","ram":"6GB","color":"Đen"}'
```

Đặt hàng. Order Service kiểm tra Inventory Service qua HTTP, lưu đơn, rồi phát sự kiện Avro lên Kafka. Notification Service nhận sự kiện và gửi email, xem được trong Mailpit:

```shell
curl -X POST http://localhost:9000/api/order \
  -H 'Content-Type: application/json' \
  -d '{"skuCode":"iphone_15","price":999.00,"quantity":2,"userDetails":{"email":"learner@example.com","firstName":"Demo","lastName":"Learner"}}'
```

Giao diện web cũng cho phép tạo sản phẩm, kiểm tra tồn kho, đặt hàng và xem các đơn đã lưu. Xem đơn bằng `curl http://localhost:9000/api/order`, rồi kiểm tra email tại `http://localhost:8025`.

### Các khái niệm được minh họa

- API Gateway định tuyến request từ client; tên service trong Docker Compose đóng vai trò DNS nội bộ cho các lời gọi giữa service.
- Order -> Inventory là HTTP đồng bộ; Order -> Notification là nhắn tin bất đồng bộ qua Kafka.
- Product, Order và Inventory sở hữu dữ liệu riêng; service này không đọc database của service khác.
- MVP chỉ chạy một instance mỗi service nên minh họa định tuyến chứ chưa có cân bằng tải ngang. Manifest Kubernetes là hướng triển khai riêng, nâng cao hơn.

## Tổng quan các service

- Product Service
- Order Service
- Inventory Service
- Notification Service
- API Gateway dùng Spring Cloud Gateway MVC
- Frontend cửa hàng dùng Angular 18

## Công nghệ sử dụng

- Spring Boot
- Angular
- MongoDB
- MySQL
- Kafka
- Keycloak
- Testcontainers với WireMock
- Grafana Stack (Prometheus, Grafana, Loki và Tempo)
- API Gateway dùng Spring Cloud Gateway MVC
- Kubernetes

## Kiến trúc ứng dụng

![Kiến trúc ứng dụng](img.png)

## Chạy ứng dụng frontend

Đảm bảo máy đã cài:

- Node.js
- NPM
- Angular CLI

Chạy các lệnh sau để khởi động frontend:

```shell
cd frontend
npm install
npm run start
```

## Build các backend service

Chạy lệnh sau để build và đóng gói các service backend thành docker image:

```shell
mvn spring-boot:build-image -DdockerPassword=<mat-khau-tai-khoan-docker>
```

Lệnh trên build và đóng gói các service thành docker image rồi đẩy lên tài khoản Docker Hub của bạn.

## Chạy các backend service trên Kubernetes

Đảm bảo máy đã cài:

- Java 21
- Docker
- Kind Cluster - https://kind.sigs.k8s.io/docs/user/quick-start/#installation

### Khởi động Kind Cluster

Chạy script `k8s/kind/create-kind-cluster.sh` để tạo cluster Kubernetes kind:

```shell
./k8s/kind/create-kind-cluster.sh
```

Script tạo kind cluster và nạp sẵn các docker image cần thiết vào cluster, giúp tiết kiệm thời gian tải image khi triển khai ứng dụng.

### Triển khai hạ tầng

Áp dụng file `k8s/manifests/infrastructure.yaml` để triển khai hạ tầng:

```shell
kubectl apply -f k8s/manifests/infrastructure.yaml
```

### Triển khai các service

Áp dụng file `k8s/manifests/applications.yaml` để triển khai các service:

```shell
kubectl apply -f k8s/manifests/applications.yaml
```

### Truy cập API Gateway

Port-forward gateway service về máy:

```shell
kubectl port-forward svc/gateway-service 9000:9000
```

### Truy cập trang quản trị Keycloak

Port-forward service keycloak về máy:

```shell
kubectl port-forward svc/keycloak 8080:8080
```

### Truy cập dashboard Grafana

Port-forward service grafana về máy:

```shell
kubectl port-forward svc/grafana 3000:3000
```
