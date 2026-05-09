/*
 * Yuuusana FullStack Project Database Schema
 * Generated on: 2026-01-05
 * 
 * This script contains all table definitions for the project.
 */

-- ==========================================
-- Core Business Tables (from schema.sql)
-- ==========================================

-- 品类表
CREATE TABLE IF NOT EXISTS category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  parent_id BIGINT COMMENT '父级ID',
  name VARCHAR(100) NOT NULL COMMENT '品类名称',
  type VARCHAR(32) NOT NULL COMMENT '品类类型(material/semi/product)',
  order_index INT NOT NULL DEFAULT 0 COMMENT '排序索引',
  create_by VARCHAR(64) COMMENT '创建者',
  create_time TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) COMMENT '更新者',
  update_time TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0:未删除,1:已删除)',
  remark VARCHAR(500) COMMENT '备注'
);

-- 原材料表
CREATE TABLE IF NOT EXISTS material (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  category_id BIGINT NOT NULL COMMENT '所属品类ID',
  name VARCHAR(100) NOT NULL COMMENT '原材料名称',
  brand_model VARCHAR(100) COMMENT '品牌/型号',
  purchase_price DECIMAL(10,2) NOT NULL COMMENT '采购价格(元)',
  weight_gram INT NOT NULL COMMENT '采购规格(克)',
  order_index INT NOT NULL DEFAULT 0 COMMENT '排序索引',
  create_by VARCHAR(64) COMMENT '创建者',
  create_time TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) COMMENT '更新者',
  update_time TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  remark VARCHAR(500) COMMENT '备注'
);

-- 半成品表
CREATE TABLE IF NOT EXISTS semi_finished (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  category_id BIGINT NOT NULL COMMENT '所属品类ID',
  name VARCHAR(100) NOT NULL COMMENT '半成品名称',
  order_index INT NOT NULL DEFAULT 0 COMMENT '排序索引',
  create_by VARCHAR(64) COMMENT '创建者',
  create_time TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) COMMENT '更新者',
  update_time TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  remark VARCHAR(500) COMMENT '备注'
);

-- 半成品配料表
CREATE TABLE IF NOT EXISTS semi_finished_ingredient (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  semi_id BIGINT NOT NULL COMMENT '半成品ID',
  material_id BIGINT NOT NULL COMMENT '原材料ID',
  weight_gram DECIMAL(12,3) NOT NULL COMMENT '用量(克)',
  loss_rate DECIMAL(5,2) NOT NULL DEFAULT 0.00 COMMENT '损耗率(%)',
  create_time TIMESTAMP COMMENT '创建时间'
);

-- 成品表
CREATE TABLE IF NOT EXISTS finished (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  category_id BIGINT NOT NULL COMMENT '所属品类ID',
  name VARCHAR(100) NOT NULL COMMENT '成品名称',
  price DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '售价(元)',
  order_index INT NOT NULL DEFAULT 0 COMMENT '排序索引',
  create_by VARCHAR(64) COMMENT '创建者',
  create_time TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) COMMENT '更新者',
  update_time TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  remark VARCHAR(500) COMMENT '备注'
);

-- 成品配料表
CREATE TABLE IF NOT EXISTS finished_ingredient (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  finished_id BIGINT NOT NULL COMMENT '成品ID',
  ref_type VARCHAR(16) NOT NULL COMMENT '关联类型(material/semi)',
  ref_id BIGINT NOT NULL COMMENT '关联ID(原材料ID或半成品ID)',
  weight_gram DECIMAL(12,3) NOT NULL COMMENT '用量(克)',
  loss_rate DECIMAL(5,2) NOT NULL DEFAULT 0.00 COMMENT '损耗率(%)',
  create_time TIMESTAMP COMMENT '创建时间'
);

-- ==========================================
-- Cost Accounting Tables (from schema_costing.sql)
-- ==========================================

-- 成本核算记录主表
CREATE TABLE IF NOT EXISTS costing_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  period_type VARCHAR(32) NOT NULL COMMENT '周期类型',
  period_start DATETIME NULL COMMENT '开始时间',
  period_end DATETIME NULL COMMENT '结束时间',
  remark VARCHAR(500) COMMENT '备注',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
);

-- 成本核算-采购记录表
CREATE TABLE IF NOT EXISTS costing_record_purchase (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  record_id BIGINT NOT NULL COMMENT '核算记录ID',
  material_id BIGINT NOT NULL COMMENT '原材料ID',
  weight_gram INT NOT NULL COMMENT '采购重量(克)',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
);

-- 成本核算-产量记录表
CREATE TABLE IF NOT EXISTS costing_record_production (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  record_id BIGINT NOT NULL COMMENT '核算记录ID',
  finished_id BIGINT NOT NULL COMMENT '成品ID',
  count INT NOT NULL COMMENT '生产数量',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
);

-- 成本核算-结果表(理论消耗)
CREATE TABLE IF NOT EXISTS costing_record_result (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  record_id BIGINT NOT NULL COMMENT '核算记录ID',
  material_id BIGINT NOT NULL COMMENT '原材料ID',
  grams DECIMAL(12,3) NOT NULL COMMENT '理论消耗量(克)',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
);
