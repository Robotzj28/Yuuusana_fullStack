# 烘焙成本核算系统 - 前端（Vue2 + Element UI + Tailwind CSS）

本项目包含品类、原材料、半成品、成品与首页核算模块，前端通过接口完成数据管理与成本计算展示，支持导出带样式的 Excel。

## 技术栈

- Vue2 (`^2.7`)
- Element UI
- Tailwind CSS
- Vite（开发与构建）

## 启动与端口

- 安装依赖：
  ```bash
  npm install
  ```
- 本地启动：
  ```bash
  npm run dev
  ```
- 默认访问 `http://localhost:5173/`；如需临时改端口而不改代码：
  ```bash
  npm run dev -- --port 5174 --strictPort
  ```

## 接口基准

- 前端基础地址在 `src/services/http.js`：`http://<当前主机>:8080/api`
- 模块接口统一位于该基准路径下：`/categories`、`/materials`、`/semi-finished`、`/finished`、`/costing-records`

## 目录结构（要点）

```
src/
├── pages/home/CostingDetail.vue    # 首页核算详情（周期、购入、产量、结果）
├── pages/material/MaterialManagement.vue
├── pages/semi/SemiFinishedManagement.vue
├── pages/finished/FinishedManagement.vue
├── services/http.js                # axios 基础配置
├── services/*Service.js            # 各模块接口封装
└── router/index.js
```

## 模块与接口

- 品类管理：`/categories`
  - 列表：`GET /categories`（`type=product|material|semi`）
  - 树：`GET /categories/tree`
  - 新增：`POST /categories`
  - 更新：`PUT /categories/{id}`
  - 删除：`DELETE /categories/{id}`
  - 顺序：`POST /categories/order`（`{ type, items: [{ categoryId, orderIndex }] }`）

- 原材料管理：`/materials`
  - 列表：`GET /materials`
  - 新增/更新/删除：`POST|PUT|DELETE /materials`
  - 排序：`POST /materials/reorder`
  - 导入：`POST /materials/import`（`multipart/form-data`）
  - 导出：`GET /materials/export`

- 半成品管理：`/semi-finished`
  - 列表：`GET /semi-finished`
  - 详情：`GET /semi-finished/{id}`（包含 `ingredients`、`indirectCost`、`lossRate`）
  - 新增/更新/删除：`POST|PUT|DELETE /semi-finished`
  - 排序：`POST /semi-finished/reorder`
  - 导出：`GET /semi-finished/export`

- 成品管理：`/finished`
  - 列表：`GET /finished`
  - 详情：`GET /finished/{id}`（`ingredients` 结构：`{ refType, refId, weightGram, lossRate }`）
  - 新增/更新/删除：`POST|PUT|DELETE /finished`
  - 排序：`POST /finished/reorder`
  - 导出：`GET /finished/export`

- 首页核算：`/costing-records`
  - 列表：`GET /costing-records`
  - 详情：`GET /costing-records/{id}`（含 `record`、`purchases`、`productions`、`results`）
  - 新增：`POST /costing-records`
  - 删除：`DELETE /costing-records/{id}`
  - 导出：`GET /costing-records/{id}/export`

## 成本计算要点

- 克单价：`gramPrice = purchasePrice / weightGram`
- 半成品克价：按配方有效用量与材料克价汇总，并包含半成品 `indirectCost` 与 `lossRate`
- 成品管理成本：对 `ingredients` 中的材料/半成品按有效用量乘以对应克价求和
- 有效用量：`effectiveWeight = weightGram / (1 - lossRate%)`
- 消耗展开：将成品中的半成品按其原材料构成等比分摊到材料层

## 导出样式（前端）

- 成品与半成品列表支持 HTML 基础的 `.xls` 导出
- 表头两行、分组合并、居中、边框、数值保留两位小数

## 数据库设计（参考）

- `category`
  - `id`、`parent_id`、`name`、`type(product|material|semi)`、`order_index`、审计与删除标记
- `material`
  - `id`、`category_id`、`name`、`brand_model`、`purchase_price`、`weight_gram`、`order_index`、审计与删除标记
- `semi_finished`
  - `id`、`category_id`、`name`、`indirect_cost`、`loss_rate`、`order_index`、审计与删除标记
- `semi_finished_ingredient`
  - `id`、`semi_id`、`material_id`、`weight_gram`、`loss_rate`
- `finished`
  - `id`、`category_id`、`name`、`price`、`order_index`、审计与删除标记
- `finished_ingredient`
  - `id`、`finished_id`、`ref_type(material|semi)`、`ref_id`、`weight_gram`、`loss_rate`
- `costing_record`
  - `id`、`period_type(day|week|month|cycle)`、`period_start`、`period_end`、审计
- `costing_purchase`
  - `id`、`record_id`、`material_id`、`grams`
- `costing_production`
  - `id`、`record_id`、`finished_id`、`count`
- `costing_result`
  - `id`、`record_id`、`material_id`、`grams`

## 开发规范

- 组件命名使用大驼峰；props/事件/插槽使用小驼峰
- 模块拆分，单一功能组件；代码简洁；必要注释
- 超过 1000 行的组件需拆分

## 许可

仅用于项目内部演示与开发对接