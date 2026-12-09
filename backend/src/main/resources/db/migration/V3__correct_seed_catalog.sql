UPDATE products SET original_price = NULL;
UPDATE products SET rating = NULL, review_count = NULL WHERE id <= 50;

UPDATE products SET active = FALSE WHERE id BETWEEN 25 AND 51;

UPDATE products SET brand_id = (SELECT id FROM brands WHERE name = 'PixelPro')
WHERE id IN (9, 18, 33, 42);
UPDATE products SET brand_id = (SELECT id FROM brands WHERE name = 'Nova')
WHERE id IN (10, 19, 34, 43);
UPDATE products SET brand_id = (SELECT id FROM brands WHERE name = 'Aster')
WHERE id IN (11, 17, 35, 41);

UPDATE products
SET image_url = 'https://live.staticflickr.com/3094/2784133799_67a56aac8c.jpg'
WHERE id IN (9, 33);
UPDATE products
SET image_url = 'https://upload.wikimedia.org/wikipedia/commons/d/d3/Air_Fryer_2020.jpg'
WHERE id IN (21, 45);

ALTER TABLE products
    ADD CONSTRAINT chk_products_price_positive CHECK (price > 0),
    ADD CONSTRAINT chk_products_original_price CHECK (original_price IS NULL OR original_price >= price),
    ADD CONSTRAINT chk_active_products_catalog_fields CHECK (
        NOT active OR (
            category_id IS NOT NULL AND brand_id IS NOT NULL
            AND image_url IS NOT NULL AND length(btrim(image_url)) > 0
        )
    );
