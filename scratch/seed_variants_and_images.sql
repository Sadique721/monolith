DELETE FROM product_images WHERE product_id = 1;
DELETE FROM product_variants WHERE product_id = 1;

INSERT INTO product_images (product_id, image_url, display_order, is_primary) VALUES
(1, 'https://images.unsplash.com/photo-1601784551446-20c9e07cdbdb?w=600', 1, 1),
(1, 'https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=600', 2, 0),
(1, 'https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=600', 3, 0);

INSERT INTO product_variants (product_id, sku, variant_name, attribute_json, price, mrp, stock_quantity) VALUES
(1, 'MOB-PRO-128GB', '128GB - Graphite Grey', '{"storage":"128GB","color":"Graphite"}', 49999.00, 54999.00, 25),
(1, 'MOB-PRO-256GB', '256GB - Sierra Blue', '{"storage":"256GB","color":"Sierra Blue"}', 54999.00, 59999.00, 15),
(1, 'MOB-PRO-512GB', '512GB - Titanium Silver', '{"storage":"512GB","color":"Titanium"}', 64999.00, 69999.00, 8);

SELECT COUNT(*) as images_count FROM product_images WHERE product_id = 1;
SELECT COUNT(*) as variants_count FROM product_variants WHERE product_id = 1;
