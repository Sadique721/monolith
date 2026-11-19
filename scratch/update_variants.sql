
UPDATE product_variants SET 
    variant_name = 'Single Pack (1 Pc)', 
    sku = 'SPG-GLASS-1PK', 
    price = 199.00, 
    mrp = 299.00 
WHERE variant_id = 1;

UPDATE product_variants SET 
    variant_name = 'Double Value Pack (2 Pcs)', 
    sku = 'SPG-GLASS-2PK', 
    price = 299.00, 
    mrp = 449.00 
WHERE variant_id = 2;

UPDATE product_variants SET 
    variant_name = 'Combo Pack with Camera Lens Protector', 
    sku = 'SPG-GLASS-COMBO', 
    price = 399.00, 
    mrp = 499.00 
WHERE variant_id = 3;
