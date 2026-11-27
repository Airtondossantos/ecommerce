ALTER TABLE product_variants
    ADD COLUMN store_id UUID;

UPDATE product_variants pv
SET store_id = p.store_id
FROM products p
WHERE pv.product_id = p.id;

ALTER TABLE product_variants
    ALTER COLUMN store_id SET NOT NULL;

ALTER TABLE product_variants
    ADD CONSTRAINT uk_product_variants_id_store UNIQUE (id, store_id);

ALTER TABLE product_variants
    ADD CONSTRAINT fk_product_variants_product_store
    FOREIGN KEY (product_id, store_id)
    REFERENCES products (id, store_id);

ALTER TABLE carts
    ADD CONSTRAINT uk_carts_id_store UNIQUE (id, store_id);

ALTER TABLE orders
    ADD CONSTRAINT uk_orders_id_store UNIQUE (id, store_id);

ALTER TABLE cart_items
    ADD COLUMN store_id UUID;

UPDATE cart_items ci
SET store_id = c.store_id
FROM carts c
WHERE ci.cart_id = c.id;

ALTER TABLE cart_items
    ALTER COLUMN store_id SET NOT NULL;

ALTER TABLE cart_items
    ADD CONSTRAINT fk_cart_items_cart_store
    FOREIGN KEY (cart_id, store_id)
    REFERENCES carts (id, store_id);

ALTER TABLE cart_items
    ADD CONSTRAINT fk_cart_items_variant_store
    FOREIGN KEY (product_variant_id, store_id)
    REFERENCES product_variants (id, store_id);

ALTER TABLE order_items
    ADD COLUMN store_id UUID;

UPDATE order_items oi
SET store_id = o.store_id
FROM orders o
WHERE oi.order_id = o.id;

ALTER TABLE order_items
    ALTER COLUMN store_id SET NOT NULL;

ALTER TABLE order_items
    ADD CONSTRAINT fk_order_items_order_store
    FOREIGN KEY (order_id, store_id)
    REFERENCES orders (id, store_id);

ALTER TABLE order_items
    ADD CONSTRAINT fk_order_items_variant_store
    FOREIGN KEY (product_variant_id, store_id)
    REFERENCES product_variants (id, store_id);
