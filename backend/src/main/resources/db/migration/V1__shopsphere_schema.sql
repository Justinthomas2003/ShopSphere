CREATE TABLE categories (
 id BIGSERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL UNIQUE, slug VARCHAR(255), image_url VARCHAR(255)
);
CREATE TABLE brands (
 id BIGSERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL UNIQUE
);
CREATE TABLE users (
 id BIGSERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL, email VARCHAR(255) NOT NULL UNIQUE,
 password VARCHAR(255) NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE user_roles (
 user_id BIGINT NOT NULL REFERENCES users(id), role VARCHAR(255) NOT NULL,
 PRIMARY KEY (user_id, role)
);
CREATE TABLE products (
 id BIGSERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL, description VARCHAR(4000),
 price NUMERIC(12,2) NOT NULL, original_price NUMERIC(12,2), image_url VARCHAR(255),
 stock INTEGER, rating DOUBLE PRECISION, review_count INTEGER, active BOOLEAN NOT NULL DEFAULT TRUE,
 category_id BIGINT REFERENCES categories(id), brand_id BIGINT REFERENCES brands(id), version BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE carts (
 id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL UNIQUE REFERENCES users(id)
);
CREATE TABLE cart_items (
 id BIGSERIAL PRIMARY KEY, cart_id BIGINT REFERENCES carts(id), product_id BIGINT NOT NULL REFERENCES products(id),
 quantity INTEGER NOT NULL
);
CREATE TABLE orders (
 id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id),
 total NUMERIC(12,2) NOT NULL, status VARCHAR(32) NOT NULL, created_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE order_items (
 id BIGSERIAL PRIMARY KEY, order_id BIGINT NOT NULL REFERENCES orders(id),
 product_id BIGINT NOT NULL REFERENCES products(id), quantity INTEGER NOT NULL,
 product_name VARCHAR(255) NOT NULL, unit_price NUMERIC(12,2) NOT NULL
);
CREATE TABLE payments (
 id BIGSERIAL PRIMARY KEY, order_id BIGINT NOT NULL UNIQUE REFERENCES orders(id),
 amount NUMERIC(12,2) NOT NULL, status VARCHAR(32) NOT NULL,
 transaction_reference VARCHAR(255) NOT NULL UNIQUE, created_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE inventory_transactions (
 id BIGSERIAL PRIMARY KEY, product_id BIGINT NOT NULL REFERENCES products(id),
 quantity_change INTEGER NOT NULL, reason VARCHAR(255) NOT NULL, created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_products_category ON products(category_id);
CREATE INDEX idx_products_brand ON products(brand_id);
CREATE INDEX idx_products_name ON products(name);
CREATE INDEX idx_cart_items_cart ON cart_items(cart_id);
CREATE INDEX idx_orders_user ON orders(user_id);
CREATE INDEX idx_orders_status ON orders(status);
