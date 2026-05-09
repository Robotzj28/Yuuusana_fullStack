# 数据库表结构文档

## 1. 基础信息表

### 1.1 品类表 (category)
用于存储原材料、半成品、成品的分类信息。

| 字段名 | 类型 | 长度 | 是否必填 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | BIGINT | - | 是 | AUTO_INCREMENT | 主键ID |
| parent_id | BIGINT | - | 否 | - | 父级品类ID |
| name | VARCHAR | 100 | 是 | - | 品类名称 |
| type | VARCHAR | 32 | 是 | - | 品类类型 (material/semi/product) |
| order_index | INT | - | 是 | 0 | 排序索引 |
| create_by | VARCHAR | 64 | 否 | - | 创建者 |
| create_time | TIMESTAMP | - | 否 | - | 创建时间 |
| update_by | VARCHAR | 64 | 否 | - | 更新者 |
| update_time | TIMESTAMP | - | 否 | - | 更新时间 |
| is_deleted | TINYINT | - | 是 | 0 | 逻辑删除 (0:正常, 1:删除) |
| remark | VARCHAR | 500 | 否 | - | 备注 |

### 1.2 原材料表 (material)
存储基础原材料信息。

| 字段名 | 类型 | 长度 | 是否必填 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | BIGINT | - | 是 | AUTO_INCREMENT | 主键ID |
| category_id | BIGINT | - | 是 | - | 所属品类ID |
| name | VARCHAR | 100 | 是 | - | 原材料名称 |
| brand_model | VARCHAR | 100 | 否 | - | 品牌/型号 |
| purchase_price | DECIMAL | 10,2 | 是 | - | 采购价格(元) |
| weight_gram | INT | - | 是 | - | 采购规格(克) |
| order_index | INT | - | 是 | 0 | 排序索引 |
| create_by | VARCHAR | 64 | 否 | - | 创建者 |
| create_time | TIMESTAMP | - | 否 | - | 创建时间 |
| update_by | VARCHAR | 64 | 否 | - | 更新者 |
| update_time | TIMESTAMP | - | 否 | - | 更新时间 |
| is_deleted | TINYINT | - | 是 | 0 | 逻辑删除 |
| remark | VARCHAR | 500 | 否 | - | 备注 |

### 1.3 半成品表 (semi_finished)
存储半成品基本信息。

| 字段名 | 类型 | 长度 | 是否必填 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | BIGINT | - | 是 | AUTO_INCREMENT | 主键ID |
| category_id | BIGINT | - | 是 | - | 所属品类ID |
| name | VARCHAR | 100 | 是 | - | 半成品名称 |
| order_index | INT | - | 是 | 0 | 排序索引 |
| create_by | VARCHAR | 64 | 否 | - | 创建者 |
| create_time | TIMESTAMP | - | 否 | - | 创建时间 |
| update_by | VARCHAR | 64 | 否 | - | 更新者 |
| update_time | TIMESTAMP | - | 否 | - | 更新时间 |
| is_deleted | TINYINT | - | 是 | 0 | 逻辑删除 |
| remark | VARCHAR | 500 | 否 | - | 备注 |

### 1.4 半成品配料表 (semi_finished_ingredient)
存储半成品的配方组成（仅包含原材料）。

| 字段名 | 类型 | 长度 | 是否必填 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | BIGINT | - | 是 | AUTO_INCREMENT | 主键ID |
| semi_id | BIGINT | - | 是 | - | 所属半成品ID |
| material_id | BIGINT | - | 是 | - | 原材料ID |
| weight_gram | DECIMAL | 12,3 | 是 | - | 用量(克) |
| loss_rate | DECIMAL | 5,2 | 是 | 0.00 | 损耗率(%) |
| create_time | TIMESTAMP | - | 否 | - | 创建时间 |

### 1.5 成品表 (finished)
存储成品（商品）基本信息。

| 字段名 | 类型 | 长度 | 是否必填 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | BIGINT | - | 是 | AUTO_INCREMENT | 主键ID |
| category_id | BIGINT | - | 是 | - | 所属品类ID |
| name | VARCHAR | 100 | 是 | - | 成品名称 |
| price | DECIMAL | 10,2 | 是 | 0.00 | 售价(元) |
| order_index | INT | - | 是 | 0 | 排序索引 |
| create_by | VARCHAR | 64 | 否 | - | 创建者 |
| create_time | TIMESTAMP | - | 否 | - | 创建时间 |
| update_by | VARCHAR | 64 | 否 | - | 更新者 |
| update_time | TIMESTAMP | - | 否 | - | 更新时间 |
| is_deleted | TINYINT | - | 是 | 0 | 逻辑删除 |
| remark | VARCHAR | 500 | 否 | - | 备注 |

### 1.6 成品配料表 (finished_ingredient)
存储成品的配方组成，支持原材料和半成品混合。

| 字段名 | 类型 | 长度 | 是否必填 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | BIGINT | - | 是 | AUTO_INCREMENT | 主键ID |
| finished_id | BIGINT | - | 是 | - | 所属成品ID |
| ref_type | VARCHAR | 16 | 是 | - | 关联类型 (material/semi) |
| ref_id | BIGINT | - | 是 | - | 关联ID |
| weight_gram | DECIMAL | 12,3 | 是 | - | 用量(克) |
| loss_rate | DECIMAL | 5,2 | 是 | 0.00 | 损耗率(%) |
| create_time | TIMESTAMP | - | 否 | - | 创建时间 |

## 2. 成本核算表

### 2.1 成本核算记录主表 (costing_record)
存储每次成本核算的基本信息。

| 字段名 | 类型 | 长度 | 是否必填 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | BIGINT | - | 是 | AUTO_INCREMENT | 主键ID |
| period_type | VARCHAR | 32 | 是 | - | 周期类型 |
| period_start | DATETIME | - | 否 | - | 开始时间 |
| period_end | DATETIME | - | 否 | - | 结束时间 |
| remark | VARCHAR | 500 | 否 | - | 备注 |
| create_time | DATETIME | - | 否 | CURRENT_TIMESTAMP | 创建时间 |

### 2.2 成本核算-采购记录表 (costing_record_purchase)
存储核算周期内的原材料采购记录。

| 字段名 | 类型 | 长度 | 是否必填 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | BIGINT | - | 是 | AUTO_INCREMENT | 主键ID |
| record_id | BIGINT | - | 是 | - | 核算记录ID |
| material_id | BIGINT | - | 是 | - | 原材料ID |
| weight_gram | INT | - | 是 | - | 采购重量(克) |
| create_time | DATETIME | - | 否 | CURRENT_TIMESTAMP | 创建时间 |

### 2.3 成本核算-产量记录表 (costing_record_production)
存储核算周期内的成品生产记录。

| 字段名 | 类型 | 长度 | 是否必填 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | BIGINT | - | 是 | AUTO_INCREMENT | 主键ID |
| record_id | BIGINT | - | 是 | - | 核算记录ID |
| finished_id | BIGINT | - | 是 | - | 成品ID |
| count | INT | - | 是 | - | 生产数量 |
| create_time | DATETIME | - | 否 | CURRENT_TIMESTAMP | 创建时间 |

### 2.4 成本核算-结果表 (costing_record_result)
存储计算得出的原材料理论消耗量。

| 字段名 | 类型 | 长度 | 是否必填 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| id | BIGINT | - | 是 | AUTO_INCREMENT | 主键ID |
| record_id | BIGINT | - | 是 | - | 核算记录ID |
| material_id | BIGINT | - | 是 | - | 原材料ID |
| grams | DECIMAL | 12,3 | 是 | - | 理论消耗量(克) |
| create_time | DATETIME | - | 否 | CURRENT_TIMESTAMP | 创建时间 |
