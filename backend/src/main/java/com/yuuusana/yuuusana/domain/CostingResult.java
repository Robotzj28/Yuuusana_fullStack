package com.yuuusana.yuuusana.domain;

import java.math.BigDecimal;

public class CostingResult {
    private Long id;
    private Long recordId;
    private Long materialId;
    private BigDecimal grams;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }
    public Long getMaterialId() { return materialId; }
    public void setMaterialId(Long materialId) { this.materialId = materialId; }
    public BigDecimal getGrams() { return grams; }
    public void setGrams(BigDecimal grams) { this.grams = grams; }
}
