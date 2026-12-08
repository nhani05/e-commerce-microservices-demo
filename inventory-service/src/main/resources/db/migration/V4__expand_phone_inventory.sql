-- Đảm bảo mỗi sku_code là duy nhất và thêm tồn kho cho các mẫu máy mới
DELETE t1 FROM t_inventory t1
INNER JOIN t_inventory t2
WHERE t1.id > t2.id AND t1.sku_code = t2.sku_code;

ALTER TABLE t_inventory
    ADD UNIQUE KEY uk_inventory_sku_code (sku_code);

INSERT IGNORE INTO t_inventory (quantity, sku_code)
VALUES (35, 'iphone_15_128_pink'),
       (20, 'galaxy_z_flip6_256_mint'),
       (60, 'xiaomi_redmi_note_13_pro_256_purple');
