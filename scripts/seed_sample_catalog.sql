-- Development-only sample catalogue. Run manually against the DairyOS PostgreSQL database.
-- Idempotent by SKU; does not create stock balances or overwrite existing products.
BEGIN;
WITH category AS (
  INSERT INTO categories (name, sort_order, status, created_at, updated_at)
  SELECT 'Sample Dairy', 100, 'ACTIVE', now(), now()
  WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Sample Dairy')
  RETURNING id
), selected_category AS (
  SELECT id FROM category
  UNION ALL
  SELECT id FROM categories WHERE name = 'Sample Dairy'
  LIMIT 1
), samples(name, description, product_type, subscribable, expiry, sku, pack_size, unit, mrp, selling_price, tax_percent, threshold) AS (
  VALUES
    ('Full Cream Milk','Sample full cream milk','MILK',true,true,'TEST-MILK-500','500','ML',35.00,32.00,0.00,10.000),
    ('Toned Milk','Sample toned milk','MILK',true,true,'TEST-TONED-1L','1','L',60.00,56.00,0.00,10.000),
    ('Fresh Curd','Sample plain curd','CURD',true,true,'TEST-CURD-400','400','G',45.00,42.00,0.00,10.000),
    ('Paneer','Sample fresh paneer','PANEER',false,true,'TEST-PANEER-200','200','G',90.00,85.00,0.00,5.000),
    ('Cow Ghee','Sample cow ghee','GHEE',false,true,'TEST-GHEE-500','500','ML',400.00,380.00,0.00,5.000)
), inserted_products AS (
  INSERT INTO products (category_id,name,description,product_type,is_subscribable,tracks_expiry,status,created_at,updated_at)
  SELECT c.id,s.name,s.description,s.product_type,s.subscribable,s.expiry,'ACTIVE',now(),now()
  FROM samples s CROSS JOIN selected_category c
  WHERE NOT EXISTS (SELECT 1 FROM product_variants v WHERE v.sku=s.sku)
  RETURNING id,name
)
INSERT INTO product_variants (product_id,sku,pack_size,unit,mrp,selling_price,tax_percent,low_stock_threshold,is_available,status,created_at,updated_at)
SELECT p.id,s.sku,s.pack_size,s.unit,s.mrp,s.selling_price,s.tax_percent,s.threshold,true,'ACTIVE',now(),now()
FROM samples s JOIN inserted_products p ON p.name=s.name
ON CONFLICT (sku) DO NOTHING;
COMMIT;

SELECT p.name,v.sku,v.pack_size,v.unit,v.selling_price
FROM product_variants v JOIN products p ON p.id=v.product_id
WHERE v.sku LIKE 'TEST-%' ORDER BY v.sku;
