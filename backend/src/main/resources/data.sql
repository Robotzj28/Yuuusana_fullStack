INSERT INTO category(id, parent_id, name, type, order_index, is_deleted) VALUES
  (1, NULL, '原材料', 'material', 0, 0),
  (2, NULL, '半成品', 'semi', 0, 0),
  (3, NULL, '产品', 'product', 0, 0);

INSERT INTO material(category_id, name, brand_model, purchase_price, weight_gram, order_index, is_deleted)
VALUES (1, '安佳黄油', 'Anchor-454g', 32.50, 1000, 0, 0),
       (1, '高筋面粉', '金像', 5.20, 1000, 1, 0);

INSERT INTO semi_finished(category_id, name, order_index, is_deleted)
VALUES (2, '法式酥皮', 0, 0);

INSERT INTO semi_finished_ingredient(semi_id, material_id, weight_gram, loss_rate, create_time)
VALUES (1, 1, 500, 2.00, NOW()),
       (1, 2, 50, 0.00, NOW());

INSERT INTO finished(category_id, name, price, order_index, is_deleted)
VALUES (3, '牛角面包', 12.00, 0, 0);

INSERT INTO finished_ingredient(finished_id, ref_type, ref_id, weight_gram, loss_rate, create_time)
VALUES (1, 'material', 1, 60, 2.00, NOW()),
       (1, 'semi', 1, 40, 3.00, NOW());
