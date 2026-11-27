ALTER TABLE coupons
    ADD CONSTRAINT uk_coupons_id_store UNIQUE (id, store_id);

ALTER TABLE orders
    ADD COLUMN coupon_id UUID;

ALTER TABLE orders
    ADD CONSTRAINT fk_orders_coupon_store
    FOREIGN KEY (coupon_id, store_id)
    REFERENCES coupons (id, store_id);
