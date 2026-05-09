package com.yuuusana.yuuusana.domain;

public class CostingProduction {
    private Long id;
    private Long recordId;
    private Long finishedId;
    private Integer count;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }
    public Long getFinishedId() { return finishedId; }
    public void setFinishedId(Long finishedId) { this.finishedId = finishedId; }
    public Integer getCount() { return count; }
    public void setCount(Integer count) { this.count = count; }
}
