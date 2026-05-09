START TRANSACTION;
CREATE TABLE IF NOT EXISTS material_dup_backup LIKE material;
INSERT INTO material_dup_backup
SELECT m.*
FROM material m
JOIN (
  SELECT category_id,
         LOWER(TRIM(name)) AS name_norm,
         LOWER(TRIM(COALESCE(brand_model,''))) AS brand_norm,
         MIN(id) AS keep_id,
         COUNT(*) AS cnt
  FROM material
  WHERE is_deleted = 0
  GROUP BY category_id, LOWER(TRIM(name)), LOWER(TRIM(COALESCE(brand_model,'')))
  HAVING COUNT(*) > 1
) t
ON m.category_id = t.category_id
AND LOWER(TRIM(m.name)) = t.name_norm
AND LOWER(TRIM(COALESCE(m.brand_model,''))) = t.brand_norm
AND m.id <> t.keep_id;
UPDATE material m
JOIN (
  SELECT category_id,
         LOWER(TRIM(name)) AS name_norm,
         LOWER(TRIM(COALESCE(brand_model,''))) AS brand_norm,
         MIN(id) AS keep_id
  FROM material
  WHERE is_deleted = 0
  GROUP BY category_id, LOWER(TRIM(name)), LOWER(TRIM(COALESCE(brand_model,'')))
  HAVING COUNT(*) > 1
) t
ON m.category_id = t.category_id
AND LOWER(TRIM(m.name)) = t.name_norm
AND LOWER(TRIM(COALESCE(m.brand_model,''))) = t.brand_norm
AND m.id <> t.keep_id
SET m.is_deleted = 1;
UPDATE material
SET name = TRIM(name),
    brand_model = TRIM(brand_model)
WHERE is_deleted = 0;
COMMIT;
ALTER TABLE material
ADD CONSTRAINT uni_material_cat_name_model_active
UNIQUE KEY (category_id, name, brand_model, is_deleted);