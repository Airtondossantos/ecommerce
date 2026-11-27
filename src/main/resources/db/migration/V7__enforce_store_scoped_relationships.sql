ALTER TABLE customers
    ADD CONSTRAINT uk_customers_id_store UNIQUE (id, store_id);

ALTER TABLE categories
    ADD CONSTRAINT uk_categories_id_store UNIQUE (id, store_id);

ALTER TABLE products
    ADD CONSTRAINT uk_products_id_store UNIQUE (id, store_id);

ALTER TABLE products
    ADD CONSTRAINT fk_products_category_store
    FOREIGN KEY (category_id, store_id)
    REFERENCES categories (id, store_id);

ALTER TABLE categories
    ADD CONSTRAINT fk_categories_parent_store
    FOREIGN KEY (parent_id, store_id)
    REFERENCES categories (id, store_id);

ALTER TABLE carts
    ADD CONSTRAINT fk_carts_customer_store
    FOREIGN KEY (customer_id, store_id)
    REFERENCES customers (id, store_id);

ALTER TABLE orders
    ADD CONSTRAINT fk_orders_customer_store
    FOREIGN KEY (customer_id, store_id)
    REFERENCES customers (id, store_id);
