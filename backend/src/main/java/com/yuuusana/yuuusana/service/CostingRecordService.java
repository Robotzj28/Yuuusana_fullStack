package com.yuuusana.yuuusana.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.yuuusana.yuuusana.domain.CostingRecord;
import com.yuuusana.yuuusana.domain.CostingPurchase;
import com.yuuusana.yuuusana.domain.CostingProduction;
import com.yuuusana.yuuusana.domain.CostingResult;
import com.yuuusana.yuuusana.exception.BusinessException;
import com.yuuusana.yuuusana.mapper.CostingRecordMapper;
import com.yuuusana.yuuusana.mapper.MaterialMapper;
import com.yuuusana.yuuusana.mapper.FinishedMapper;
import com.yuuusana.yuuusana.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CostingRecordService {
    private final CostingRecordMapper mapper;
    private final MaterialMapper materialMapper;
    private final FinishedMapper finishedMapper;
    private final CategoryMapper categoryMapper;

    public PageInfo<CostingRecord> list(int pageNum, int pageSize) {
        /**
         * 分页查询核算记录
         * @param pageNum 页码
         * @param pageSize 每页数量
         * @return 分页对象
         */
        PageHelper.startPage(pageNum, pageSize);
        return PageInfo.of(mapper.selectList());
    }

    public CostingRecord get(Long id) { return mapper.selectById(id); }

    public List<CostingPurchase> getPurchases(Long recordId) { return mapper.selectPurchases(recordId); }
    public List<CostingProduction> getProductions(Long recordId) { return mapper.selectProductions(recordId); }
    public List<CostingResult> getResults(Long recordId) { return mapper.selectResults(recordId); }

    public Long create(CostingRecord record, List<CostingPurchase> purchases, List<CostingProduction> productions, List<CostingResult> results) {
        /**
         * 保存核算记录（主记录+购入+产量+结果）
         * @param record 主记录
         * @param purchases 购入列表
         * @param productions 产量列表
         * @param results 结果列表
         * @return 新记录ID
         */
        record.setCreateTime(LocalDateTime.now());
        try {
            mapper.insertRecord(record);
            Long id = record.getId();
            if (purchases != null && !purchases.isEmpty()) {
                for (CostingPurchase p : purchases) p.setRecordId(id);
                mapper.batchInsertPurchases(purchases);
            }
            if (productions != null && !productions.isEmpty()) {
                for (CostingProduction p : productions) p.setRecordId(id);
                mapper.batchInsertProductions(productions);
            }
            if (results != null && !results.isEmpty()) {
                for (CostingResult r : results) r.setRecordId(id);
                mapper.batchInsertResults(results);
            }
            return id;
        } catch (Exception e) {
            log.error("Create costing record failed", e);
            throw new BusinessException("保存核算记录失败", e);
        }
    }

    public void delete(Long id) {
        try {
            mapper.deletePurchases(id);
            mapper.deleteProductions(id);
            mapper.deleteResults(id);
            mapper.deleteRecord(id);
        } catch (Exception e) {
            log.error("Delete costing record failed id={}", id, e);
            throw new BusinessException("删除核算记录失败", e);
        }
    }

    public byte[] export(Long id) {
        try {
            CostingRecord r = mapper.selectById(id);
            List<CostingPurchase> ps = mapper.selectPurchases(id);
            List<CostingProduction> pr = mapper.selectProductions(id);
            List<CostingResult> rs = mapper.selectResults(id);
            org.apache.poi.xssf.usermodel.XSSFWorkbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = wb.createSheet("核算记录");
            int row = 0;
            org.apache.poi.xssf.usermodel.XSSFRow h = sheet.createRow(row++);
            h.createCell(0).setCellValue("记录ID"); h.createCell(1).setCellValue(r.getId());
            org.apache.poi.xssf.usermodel.XSSFRow h2 = sheet.createRow(row++);
            h2.createCell(0).setCellValue("周期类型"); h2.createCell(1).setCellValue(r.getPeriodType());
            org.apache.poi.xssf.usermodel.XSSFRow h3 = sheet.createRow(row++);
            h3.createCell(0).setCellValue("开始时间"); h3.createCell(1).setCellValue(String.valueOf(r.getPeriodStart()));
            org.apache.poi.xssf.usermodel.XSSFRow h4 = sheet.createRow(row++);
            h4.createCell(0).setCellValue("结束时间"); h4.createCell(1).setCellValue(String.valueOf(r.getPeriodEnd()));
            row++;
            org.apache.poi.xssf.usermodel.XSSFRow ph = sheet.createRow(row++);
            ph.createCell(0).setCellValue("购入-材料ID"); ph.createCell(1).setCellValue("材料名称"); ph.createCell(2).setCellValue("品类"); ph.createCell(3).setCellValue("重量(g)");
            for (CostingPurchase p : ps) {
                org.apache.poi.xssf.usermodel.XSSFRow r0 = sheet.createRow(row++);
                r0.createCell(0).setCellValue(p.getMaterialId());
                String mName = "-"; String cat = "-";
                try {
                    com.yuuusana.yuuusana.domain.Material m = materialMapper.selectById(p.getMaterialId());
                    if (m != null) {
                        mName = m.getName() == null ? "-" : m.getName();
                        com.yuuusana.yuuusana.domain.Category c = categoryMapper.selectById(m.getCategoryId());
                        cat = (c != null && c.getName() != null) ? c.getName() : "-";
                    }
                } catch (Exception ignore) {}
                r0.createCell(1).setCellValue(mName);
                r0.createCell(2).setCellValue(cat);
                r0.createCell(3).setCellValue(p.getWeightGram());
            }
            row++;
            org.apache.poi.xssf.usermodel.XSSFRow prh = sheet.createRow(row++);
            prh.createCell(0).setCellValue("产量-成品ID"); prh.createCell(1).setCellValue("成品名称"); prh.createCell(2).setCellValue("品类"); prh.createCell(3).setCellValue("数量");
            for (CostingProduction p0 : pr) {
                org.apache.poi.xssf.usermodel.XSSFRow r1 = sheet.createRow(row++);
                r1.createCell(0).setCellValue(p0.getFinishedId());
                String fName = "-"; String fCat = "-";
                try {
                    com.yuuusana.yuuusana.domain.Finished f = finishedMapper.selectById(p0.getFinishedId());
                    if (f != null) {
                        fName = f.getName() == null ? "-" : f.getName();
                        com.yuuusana.yuuusana.domain.Category c = categoryMapper.selectById(f.getCategoryId());
                        fCat = (c != null && c.getName() != null) ? c.getName() : "-";
                    }
                } catch (Exception ignore) {}
                r1.createCell(1).setCellValue(fName);
                r1.createCell(2).setCellValue(fCat);
                r1.createCell(3).setCellValue(p0.getCount());
            }
            row++;
            org.apache.poi.xssf.usermodel.XSSFRow rsh = sheet.createRow(row++);
            rsh.createCell(0).setCellValue("结果-材料ID"); rsh.createCell(1).setCellValue("材料名称"); rsh.createCell(2).setCellValue("消耗(g)");
            for (CostingResult rr : rs) {
                org.apache.poi.xssf.usermodel.XSSFRow r2 = sheet.createRow(row++);
                r2.createCell(0).setCellValue(rr.getMaterialId());
                String name = "-";
                try {
                    com.yuuusana.yuuusana.domain.Material m = materialMapper.selectById(rr.getMaterialId());
                    if (m != null && m.getName() != null) name = m.getName();
                } catch (Exception ignore) {}
                r2.createCell(1).setCellValue(name);
                r2.createCell(2).setCellValue(rr.getGrams() == null ? 0d : rr.getGrams().doubleValue());
            }
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            wb.write(out);
            wb.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Export costing record failed id={}", id, e);
            throw new BusinessException("导出核算记录失败", e);
        }
    }
}
