```mermaid
erDiagram
    Category {
        bigint id PK
        bigint parent_id FK
        varchar name "品类名称"
        varchar type "类型: product/material/semi"
        int order_index
        varchar create_by
        datetime create_time
        varchar update_by
        datetime update_time
        int is_deleted
        varchar remark
    }

    Material {
        bigint id PK
        bigint category_id FK
        varchar name "名称"
        varchar brand_model "品牌/型号"
        decimal purchase_price "采购价"
        int weight_gram "重量(g)"
        int order_index
        varchar create_by
        datetime create_time
        varchar update_by
        datetime update_time
        int is_deleted
        varchar remark
    }

    SemiFinished {
        bigint id PK
        bigint category_id FK
        varchar name "名称"
        int order_index
        varchar create_by
        datetime create_time
        varchar update_by
        datetime update_time
        int is_deleted
        varchar remark
    }

    SemiFinishedIngredient {
        bigint id PK
        bigint semi_id FK
        bigint material_id FK
        decimal weight_gram "重量(g)"
        double loss_rate "损耗率(%)"
    }

    Finished {
        bigint id PK
        bigint category_id FK
        varchar name "名称"
        decimal price "售价"
        int order_index
        varchar create_by
        datetime create_time
        varchar update_by
        datetime update_time
        int is_deleted
        varchar remark
    }

    FinishedIngredient {
        bigint id PK
        bigint finished_id FK
        varchar ref_type "类型: material/semi"
        bigint ref_id "关联ID(Material/Semi)"
        decimal weight_gram "重量(g)"
        double loss_rate "损耗率(%)"
    }

    %% Relationships
    Category ||--o{ Material : "contains"
    Category ||--o{ SemiFinished : "contains"
    Category ||--o{ Finished : "contains"
    Category ||--o{ Category : "parent"
    
    SemiFinished ||--o{ SemiFinishedIngredient : "has ingredients"
    Material ||--o{ SemiFinishedIngredient : "used in"
    
    Finished ||--o{ FinishedIngredient : "has ingredients"
    
    %% Polymorphic relationships (represented as loose associations)
    Material ||--o{ FinishedIngredient : "used in (if ref_type=material)"
    SemiFinished ||--o{ FinishedIngredient : "used in (if ref_type=semi)"
```