package com.yuuusana.yuuusana.web.dto;

import java.util.List;

public class CategoryOrderRequest {
    private String type;
    private List<Item> items;

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public List<Item> getItems() { return items; }
    public void setItems(List<Item> items) { this.items = items; }

    public static class Item {
        private Long categoryId;
        private Integer orderIndex;

        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
        public Integer getOrderIndex() { return orderIndex; }
        public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }
    }
}

