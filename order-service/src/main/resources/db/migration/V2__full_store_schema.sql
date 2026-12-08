ALTER TABLE `t_orders`
    ADD COLUMN `customer_name`    VARCHAR(255)   DEFAULT 'Khách hàng',
    ADD COLUMN `customer_email`   VARCHAR(255)   DEFAULT 'learner@example.com',
    ADD COLUMN `customer_phone`   VARCHAR(50)    DEFAULT '',
    ADD COLUMN `shipping_address` VARCHAR(500)   DEFAULT '',
    ADD COLUMN `payment_method`   VARCHAR(50)    DEFAULT 'COD',
    ADD COLUMN `payment_status`   VARCHAR(50)    DEFAULT 'UNPAID',
    ADD COLUMN `status`           VARCHAR(50)    DEFAULT 'PENDING',
    ADD COLUMN `subtotal`         DECIMAL(19, 2) DEFAULT 0.00,
    ADD COLUMN `discount_amount`  DECIMAL(19, 2) DEFAULT 0.00,
    ADD COLUMN `voucher_code`     VARCHAR(64)    DEFAULT NULL,
    ADD COLUMN `total_amount`     DECIMAL(19, 2) DEFAULT 0.00,
    ADD COLUMN `note`             VARCHAR(500)   DEFAULT NULL,
    ADD COLUMN `created_at`       TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN `updated_at`       TIMESTAMP      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP;

UPDATE `t_orders`
SET `subtotal`     = COALESCE(`price`, 0.00),
    `total_amount` = COALESCE(`price`, 0.00),
    `status`       = 'CONFIRMED'
WHERE `total_amount` = 0.00 AND `price` IS NOT NULL;

CREATE TABLE `t_order_items`
(
    `id`           BIGINT(20) NOT NULL AUTO_INCREMENT,
    `order_id`     BIGINT(20) NOT NULL,
    `sku_code`     VARCHAR(255)   NOT NULL,
    `product_name` VARCHAR(255)   DEFAULT NULL,
    `price`        DECIMAL(19, 2) NOT NULL,
    `quantity`     INT(11)        NOT NULL,
    `line_total`   DECIMAL(19, 2) NOT NULL,
    `color`        VARCHAR(100)   DEFAULT NULL,
    `storage`      VARCHAR(100)   DEFAULT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_order_items_order` FOREIGN KEY (`order_id`) REFERENCES `t_orders` (`id`) ON DELETE CASCADE
);

INSERT INTO `t_order_items` (`order_id`, `sku_code`, `product_name`, `price`, `quantity`, `line_total`)
SELECT `id`,
       COALESCE(`sku_code`, 'unknown'),
       COALESCE(`sku_code`, 'Điện thoại'),
       CASE WHEN COALESCE(`quantity`, 1) > 0 THEN COALESCE(`price`, 0) / `quantity` ELSE COALESCE(`price`, 0) END,
       COALESCE(`quantity`, 1),
       COALESCE(`price`, 0)
FROM `t_orders`
WHERE `sku_code` IS NOT NULL;

CREATE TABLE `t_vouchers`
(
    `id`                  BIGINT(20)     NOT NULL AUTO_INCREMENT,
    `code`                VARCHAR(64)    NOT NULL,
    `description`         VARCHAR(255)   NOT NULL,
    `discount_type`       VARCHAR(20)    NOT NULL DEFAULT 'PERCENT',
    `discount_value`      DECIMAL(19, 2) NOT NULL,
    `min_order_amount`    DECIMAL(19, 2) NOT NULL DEFAULT 0.00,
    `max_discount_amount` DECIMAL(19, 2)          DEFAULT NULL,
    `usage_limit`         INT(11)        NOT NULL DEFAULT 100,
    `used_count`          INT(11)        NOT NULL DEFAULT 0,
    `active`              TINYINT(1)     NOT NULL DEFAULT 1,
    `expires_at`          TIMESTAMP      NULL     DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_voucher_code` (`code`)
);

INSERT INTO `t_vouchers` (`code`, `description`, `discount_type`, `discount_value`, `min_order_amount`, `max_discount_amount`, `usage_limit`, `active`)
VALUES ('WELCOME10', 'Giảm 10% (tối đa $150) cho đơn hàng từ $500', 'PERCENT', 10.00, 500.00, 150.00, 200, 1),
       ('NORTHSTAR50', 'Giảm trực tiếp $50 cho đơn từ $400', 'FIXED', 50.00, 400.00, NULL, 150, 1),
       ('FLAGSHIP120', 'Ưu đãi Flagship: Giảm $120 cho đơn từ $1,000', 'FIXED', 120.00, 1000.00, NULL, 100, 1),
       ('VIP200', 'Đặc quyền VIP: Giảm $200 cho đơn từ $1,800', 'FIXED', 200.00, 1800.00, NULL, 50, 1);

CREATE TABLE `t_accounts`
(
    `id`            BIGINT(20)   NOT NULL AUTO_INCREMENT,
    `email`         VARCHAR(255) NOT NULL,
    `first_name`    VARCHAR(100) NOT NULL,
    `last_name`     VARCHAR(100) NOT NULL,
    `phone`         VARCHAR(50)  DEFAULT '',
    `address`       VARCHAR(500) DEFAULT '',
    `password_hash` VARCHAR(255) NOT NULL,
    `role`          VARCHAR(30)  NOT NULL DEFAULT 'CUSTOMER',
    `created_at`    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_account_email` (`email`)
);

INSERT INTO `t_accounts` (`email`, `first_name`, `last_name`, `phone`, `address`, `password_hash`, `role`)
VALUES ('minh.nguyen@example.com', 'Minh', 'Nguyễn', '0901234567', '128 Nguyễn Huệ, Quận 1, TP. Hồ Chí Minh', '123456', 'CUSTOMER'),
       ('lan.tran@example.com', 'Hương Lan', 'Trần', '0918765432', '54 Lý Thường Kiệt, Hoàn Kiếm, Hà Nội', '123456', 'CUSTOMER'),
       ('admin@northstar.vn', 'Quản trị viên', 'Northstar', '0999888777', 'Northstar Flagship Center, Quận 1, TP. Hồ Chí Minh', 'admin123', 'ADMIN');
