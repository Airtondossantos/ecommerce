ALTER TABLE users
    ADD CONSTRAINT uk_users_id_store UNIQUE (id, store_id);

ALTER TABLE customers
    ADD COLUMN user_id UUID;

ALTER TABLE customers
    ADD CONSTRAINT uk_customers_user UNIQUE (user_id);

ALTER TABLE customers
    ADD CONSTRAINT fk_customers_user_store
        FOREIGN KEY (user_id, store_id) REFERENCES users (id, store_id);
