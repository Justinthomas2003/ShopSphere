ALTER TABLE products ALTER COLUMN stock SET NOT NULL;

ALTER TABLE products
    ADD CONSTRAINT chk_products_name_nonblank CHECK (length(btrim(name)) > 0),
    ADD CONSTRAINT chk_products_price_nonnegative CHECK (price >= 0),
    ADD CONSTRAINT chk_products_stock_nonnegative CHECK (stock >= 0);
