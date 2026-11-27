CREATE TABLE shipping (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders (id),
    carrier VARCHAR(100) NOT NULL,
    service_name VARCHAR(150),
    tracking_code VARCHAR(150),
    tracking_url VARCHAR(2048),
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    cost NUMERIC(12, 2) NOT NULL CHECK (cost >= 0),
    shipped_at TIMESTAMP WITH TIME ZONE,
    delivered_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE coupons (
    id UUID PRIMARY KEY,
    store_id UUID NOT NULL REFERENCES stores (id),
    code VARCHAR(50) NOT NULL,
    discount_type VARCHAR(20) NOT NULL,
    discount_value NUMERIC(12, 2) NOT NULL CHECK (discount_value > 0),
    minimum_order_amount NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (minimum_order_amount >= 0),
    maximum_discount_amount NUMERIC(12, 2) CHECK (maximum_discount_amount >= 0),
    usage_limit INTEGER CHECK (usage_limit > 0),
    usage_count INTEGER NOT NULL DEFAULT 0 CHECK (usage_count >= 0),
    starts_at TIMESTAMP WITH TIME ZONE,
    expires_at TIMESTAMP WITH TIME ZONE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_coupons_store_code UNIQUE (store_id, code),
    CONSTRAINT ck_coupons_valid_period CHECK (expires_at IS NULL OR starts_at IS NULL OR expires_at > starts_at)
);

CREATE TABLE themes (
    id UUID PRIMARY KEY,
    store_id UUID NOT NULL UNIQUE REFERENCES stores (id),
    name VARCHAR(100) NOT NULL,
    primary_color VARCHAR(7),
    secondary_color VARCHAR(7),
    accent_color VARCHAR(7),
    font_family VARCHAR(100),
    logo_url VARCHAR(2048),
    favicon_url VARCHAR(2048),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE banners (
    id UUID PRIMARY KEY,
    store_id UUID NOT NULL REFERENCES stores (id),
    title VARCHAR(150) NOT NULL,
    subtitle VARCHAR(500),
    image_url VARCHAR(2048) NOT NULL,
    target_url VARCHAR(2048),
    sort_order INTEGER NOT NULL DEFAULT 0 CHECK (sort_order >= 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    starts_at TIMESTAMP WITH TIME ZONE,
    ends_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_banners_valid_period CHECK (ends_at IS NULL OR starts_at IS NULL OR ends_at > starts_at)
);

CREATE INDEX idx_shipping_order_id ON shipping (order_id);
CREATE INDEX idx_shipping_tracking_code ON shipping (tracking_code);
CREATE INDEX idx_coupons_store_active ON coupons (store_id, active);
CREATE INDEX idx_banners_store_active_sort ON banners (store_id, active, sort_order);
