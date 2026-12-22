-- Assign unique studio-curated imagery per seeded catalog item (products 1..32)
UPDATE products
SET image_url = CONCAT('catalog/prod-', product_id, '.jpg')
WHERE product_id BETWEEN 1 AND 32;

UPDATE product_images
SET image_url = CONCAT('catalog/prod-', product_id, '.jpg')
WHERE is_primary = TRUE
  AND product_id BETWEEN 1 AND 32;

UPDATE product_images
SET image_url = CASE product_id
    WHEN 8 THEN 'catalog/alt-denim.jpg'
    WHEN 25 THEN 'catalog/alt-kids-dress.jpg'
    WHEN 27 THEN 'catalog/alt-tote.jpg'
    WHEN 30 THEN 'catalog/alt-aviator.jpg'
    ELSE CONCAT('catalog/prod-', IF(product_id = 32, 27, product_id + 1), '.jpg')
END
WHERE sort_order = 1
  AND is_primary = FALSE
  AND product_id BETWEEN 1 AND 32;
