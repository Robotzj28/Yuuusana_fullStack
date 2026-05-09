CREATE TABLE IF NOT EXISTS category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  parent_id BIGINT,
  name VARCHAR(100) NOT NULL,
  type VARCHAR(32) NOT NULL,
  order_index INT NOT NULL DEFAULT 0,
  create_by VARCHAR(64),
  create_time TIMESTAMP,
  update_by VARCHAR(64),
  update_time TIMESTAMP,
  is_deleted TINYINT NOT NULL DEFAULT 0,
  remark VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS material (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  category_id BIGINT NOT NULL,
  name VARCHAR(100) NOT NULL,
  brand_model VARCHAR(100),
  purchase_price DECIMAL(10,2) NOT NULL,
  weight_gram INT NOT NULL,
  order_index INT NOT NULL DEFAULT 0,
  create_by VARCHAR(64),
  create_time TIMESTAMP,
  update_by VARCHAR(64),
  update_time TIMESTAMP,
  is_deleted TINYINT NOT NULL DEFAULT 0,
  remark VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS semi_finished (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  category_id BIGINT NOT NULL,
  name VARCHAR(100) NOT NULL,
  order_index INT NOT NULL DEFAULT 0,
  create_by VARCHAR(64),
  create_time TIMESTAMP,
  update_by VARCHAR(64),
  update_time TIMESTAMP,
  is_deleted TINYINT NOT NULL DEFAULT 0,
  remark VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS semi_finished_ingredient (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  semi_id BIGINT NOT NULL,
  material_id BIGINT NOT NULL,
  weight_gram DECIMAL(12,3) NOT NULL,
  loss_rate DECIMAL(5,2) NOT NULL DEFAULT 0.00,
  create_time TIMESTAMP
);

CREATE TABLE IF NOT EXISTS finished (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  category_id BIGINT NOT NULL,
  name VARCHAR(100) NOT NULL,
  price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  order_index INT NOT NULL DEFAULT 0,
  create_by VARCHAR(64),
  create_time TIMESTAMP,
  update_by VARCHAR(64),
  update_time TIMESTAMP,
  is_deleted TINYINT NOT NULL DEFAULT 0,
  remark VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS finished_ingredient (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  finished_id BIGINT NOT NULL,
  ref_type VARCHAR(16) NOT NULL,
  ref_id BIGINT NOT NULL,
  weight_gram DECIMAL(12,3) NOT NULL,
  loss_rate DECIMAL(5,2) NOT NULL DEFAULT 0.00,
  create_time TIMESTAMP
);
