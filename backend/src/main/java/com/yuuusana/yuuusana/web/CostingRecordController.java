package com.yuuusana.yuuusana.web;

import com.github.pagehelper.PageInfo;
import com.yuuusana.yuuusana.common.AjaxResult;
import com.yuuusana.yuuusana.common.TableDataInfo;
import com.yuuusana.yuuusana.domain.CostingRecord;
import com.yuuusana.yuuusana.domain.CostingPurchase;
import com.yuuusana.yuuusana.domain.CostingProduction;
import com.yuuusana.yuuusana.domain.CostingResult;
import com.yuuusana.yuuusana.service.CostingRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ContentDisposition;
import java.nio.charset.StandardCharsets;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/costing-records")
@RequiredArgsConstructor
public class CostingRecordController {
    private final CostingRecordService service;

    @GetMapping
    /**
     * 分页查询核算记录
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @return 表格数据
     */
    public TableDataInfo<CostingRecord> list(@RequestParam(defaultValue = "1") Integer pageNum,
                                             @RequestParam(defaultValue = "10") Integer pageSize) {
        PageInfo<CostingRecord> page = service.list(pageNum, pageSize);
        return new TableDataInfo<>(page.getTotal(), page.getList());
    }

    @GetMapping("/{id}")
    /**
     * 查询核算记录详情
     * @param id 记录ID
     * @return 记录、购入、产量、结果集合
     */
    public AjaxResult get(@PathVariable Long id) {
        CostingRecord r = service.get(id);
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("record", r);
        data.put("purchases", service.getPurchases(id));
        data.put("productions", service.getProductions(id));
        data.put("results", service.getResults(id));
        return AjaxResult.success(data);
    }

    @PostMapping
    /**
     * 保存核算记录
     * @param body 请求体：periodType/periodStart/periodEnd，purchases/productions/results
     * @return 新记录ID
     */
    public AjaxResult create(@RequestBody Map<String, Object> body) {
        CostingRecord r = new CostingRecord();
        r.setPeriodType(String.valueOf(body.get("periodType")));
        try {
            Object ps = body.get("periodStart");
            Object pe = body.get("periodEnd");
            if (ps != null) r.setPeriodStart(LocalDateTime.parse(String.valueOf(ps).replace(" ", "T")));
            if (pe != null) r.setPeriodEnd(LocalDateTime.parse(String.valueOf(pe).replace(" ", "T")));
        } catch (Exception ignore) {}
        List<Map<String, Object>> pList = (List<Map<String, Object>>) body.getOrDefault("purchases", java.util.Collections.emptyList());
        List<Map<String, Object>> prodList = (List<Map<String, Object>>) body.getOrDefault("productions", java.util.Collections.emptyList());
        List<Map<String, Object>> resList = (List<Map<String, Object>>) body.getOrDefault("results", java.util.Collections.emptyList());
        List<CostingPurchase> purchases = new java.util.ArrayList<>();
        for (Map<String, Object> m : pList) {
            CostingPurchase cp = new CostingPurchase();
            cp.setMaterialId(m.get("materialId") == null ? null : Long.valueOf(String.valueOf(m.get("materialId"))));
            cp.setWeightGram(m.get("weightGram") == null ? 0 : Integer.valueOf(String.valueOf(m.get("weightGram"))));
            purchases.add(cp);
        }
        List<CostingProduction> productions = new java.util.ArrayList<>();
        for (Map<String, Object> m : prodList) {
            CostingProduction cp = new CostingProduction();
            cp.setFinishedId(m.get("finishedId") == null ? null : Long.valueOf(String.valueOf(m.get("finishedId"))));
            cp.setCount(m.get("count") == null ? 0 : Integer.valueOf(String.valueOf(m.get("count"))));
            productions.add(cp);
        }
        List<CostingResult> results = new java.util.ArrayList<>();
        for (Map<String, Object> m : resList) {
            CostingResult cr = new CostingResult();
            cr.setMaterialId(m.get("materialId") == null ? null : Long.valueOf(String.valueOf(m.get("materialId"))));
            java.math.BigDecimal grams = null;
            try { grams = new java.math.BigDecimal(String.valueOf(m.get("grams"))); } catch (Exception ignore) {}
            cr.setGrams(grams);
            results.add(cr);
        }
        Long id = service.create(r, purchases, productions, results);
        return AjaxResult.success(java.util.Collections.singletonMap("id", id));
    }

    @DeleteMapping("/{id}")
    /** 删除核算记录（含购入、产量、结果） */
    public AjaxResult delete(@PathVariable Long id) { service.delete(id); return AjaxResult.success(); }

    @GetMapping("/{id}/export")
    /** 导出核算记录为Excel */
    public ResponseEntity<byte[]> export(@PathVariable Long id) {
        byte[] bytes = service.export(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        String today = java.time.LocalDate.now().toString();
        headers.setContentDisposition(ContentDisposition.attachment().filename("核算记录-" + id + "-" + today + ".xlsx", StandardCharsets.UTF_8).build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
