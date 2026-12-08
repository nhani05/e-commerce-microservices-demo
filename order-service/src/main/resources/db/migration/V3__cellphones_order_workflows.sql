ALTER TABLE `t_orders`
    ADD COLUMN `delivery_type`      VARCHAR(30)    DEFAULT 'HOME_DELIVERY',
    ADD COLUMN `pickup_store`       VARCHAR(255)   DEFAULT NULL,
    ADD COLUMN `payment_plan`       VARCHAR(30)    DEFAULT 'FULL',
    ADD COLUMN `installment_months` INT(11)        DEFAULT 0,
    ADD COLUMN `warranty_package`   VARCHAR(120)   DEFAULT NULL,
    ADD COLUMN `warranty_fee`       DECIMAL(19, 2) DEFAULT 0.00,
    ADD COLUMN `trade_in_device`    VARCHAR(255)   DEFAULT NULL,
    ADD COLUMN `trade_in_estimate`  DECIMAL(19, 2) DEFAULT 0.00,
    ADD COLUMN `smember_tier`       VARCHAR(30)    DEFAULT 'S-MEM',
    ADD COLUMN `smember_discount`   DECIMAL(19, 2) DEFAULT 0.00;

ALTER TABLE `t_accounts`
    ADD COLUMN `member_tier` VARCHAR(30) DEFAULT 'S-MEM';

UPDATE `t_accounts` SET `member_tier` = 'S-VIP' WHERE `email` = 'minh.nguyen@example.com';
UPDATE `t_accounts` SET `member_tier` = 'S-STUDENT' WHERE `email` = 'lan.tran@example.com';
UPDATE `t_accounts` SET `member_tier` = 'ADMIN' WHERE `role` = 'ADMIN';

-- Tắt các voucher USD cũ nếu còn và nạp bộ Voucher VNĐ chuẩn CellphoneS
UPDATE `t_vouchers` SET `active` = 0 WHERE `code` IN ('WELCOME10', 'NORTHSTAR50', 'FLAGSHIP120', 'VIP200');

INSERT IGNORE INTO `t_vouchers` (`code`, `description`, `discount_type`, `discount_value`, `min_order_amount`, `max_discount_amount`, `usage_limit`, `active`)
VALUES ('CPS500K', 'Giảm ngay 500.000₫ cho đơn từ 10.000.000₫', 'FIXED', 500000.00, 10000000.00, NULL, 300, 1),
       ('SMEMBER1TR', 'Ưu đãi Flagship giảm 1.000.000₫ cho đơn từ 22.000.000₫', 'FIXED', 1000000.00, 22000000.00, NULL, 200, 1),
       ('HSSV300K', 'Đặc quyền S-Student giảm 300.000₫ cho đơn từ 5.000.000₫', 'FIXED', 300000.00, 5000000.00, NULL, 500, 1),
       ('SUPER5', 'Hot Sale giảm 5% (tối đa 1.500.000₫) cho đơn từ 15.000.000₫', 'PERCENT', 5.00, 15000000.00, 1500000.00, 150, 1);
