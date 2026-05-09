package com.yuuusana.yuuusana.common;

import java.util.List;

public class TableDataInfo<T> {
    private int code = 200;
    private String msg = "success";
    private long total;
    private List<T> rows;

    public TableDataInfo() {}

    public TableDataInfo(long total, List<T> rows) {
        this.total = total;
        this.rows = rows;
    }

    public int getCode() { return code; }
    public void setCode(int code) { this.code = code; }
    public String getMsg() { return msg; }
    public void setMsg(String msg) { this.msg = msg; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public List<T> getRows() { return rows; }
    public void setRows(List<T> rows) { this.rows = rows; }
}
