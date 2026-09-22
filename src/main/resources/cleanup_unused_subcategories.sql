-- 1. Heal orphan product 1001 with valid category and subcategory
UPDATE entitykart.products
SET category_id = 1, sub_category_id = 1
WHERE product_id = 1001;

-- 2. Delete all unused subcategories that have zero products linked
DELETE FROM entitykart.sub_categories
WHERE sub_category_id NOT IN (
    SELECT DISTINCT sub_category_id FROM entitykart.products WHERE sub_category_id IS NOT NULL
);

-- 3. Verification query
SELECT c.category_id, c.category_name, s.sub_category_id, s.child_category, COUNT(p.product_id) as product_count
FROM entitykart.categories c
JOIN entitykart.sub_categories s ON c.category_id = s.category_id
LEFT JOIN entitykart.products p ON s.sub_category_id = p.sub_category_id
GROUP BY c.category_id, c.category_name, s.sub_category_id, s.child_category
ORDER BY c.category_id ASC;
