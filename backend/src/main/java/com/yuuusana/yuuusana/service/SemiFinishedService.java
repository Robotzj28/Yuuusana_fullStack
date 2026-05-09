package com.yuuusana.yuuusana.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.yuuusana.yuuusana.domain.SemiFinished;
import com.yuuusana.yuuusana.domain.SemiFinishedIngredient;
import com.yuuusana.yuuusana.mapper.MaterialMapper;
import com.yuuusana.yuuusana.mapper.CategoryMapper;
import com.yuuusana.yuuusana.exception.BusinessException;
import com.yuuusana.yuuusana.mapper.SemiFinishedMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SemiFinishedService {
    private final SemiFinishedMapper semiFinishedMapper;
    private final MaterialMapper materialMapper;
    private final CategoryMapper categoryMapper;

    public PageInfo<SemiFinished> list(Long categoryId, String keyword, int pageNum, int pageSize) {
        /**
         * 分页查询半成品列表
         * @param categoryId 品类ID
         * @param keyword 关键字
         * @param pageNum 页码
         * @param pageSize 每页数量
         * @return 分页对象
         */
        PageHelper.startPage(pageNum, pageSize);
        List<SemiFinished> list = semiFinishedMapper.selectList(categoryId, keyword);
        return PageInfo.of(list);
    }

    public SemiFinished get(Long id) {
        /**
         * 查询半成品详情（含配料）
         * @param id 半成品ID
         * @return 详情
         */
        SemiFinished s = semiFinishedMapper.selectById(id);
        if (s != null) {
            s.setIngredients(semiFinishedMapper.selectIngredients(id));
        }
        return s;
    }

    public int create(SemiFinished s, String operator) {
        /**
         * 新增半成品并设置默认排序索引
         * @param s 半成品
         * @param operator 操作人
         * @return 影响行数
         */
        s.setCreateBy(operator);
        s.setCreateTime(LocalDateTime.now());
        s.setUpdateBy(operator);
        s.setUpdateTime(LocalDateTime.now());
        s.setIsDeleted(0);
        try {
            Integer max = (s.getCategoryId() != null) ? semiFinishedMapper.selectMaxOrderIndex(s.getCategoryId()) : -1;
            s.setOrderIndex(((max == null) ? -1 : max) + 1);
        } catch (Exception e) {
            s.setOrderIndex(0);
        }
        try {
            int rows = semiFinishedMapper.insert(s);
            if (rows > 0 && s.getIngredients() != null && !s.getIngredients().isEmpty()) {
                for (SemiFinishedIngredient i : s.getIngredients()) { i.setSemiId(s.getId()); }
                semiFinishedMapper.batchInsertIngredients(s.getIngredients());
            }
            return rows;
        } catch (Exception e) {
            log.error("Create semi-finished error name={} categoryId={}", s.getName(), s.getCategoryId(), e);
            throw new BusinessException("创建半成品失败", e);
        }
    }

    public int update(SemiFinished s, String operator) {
        /**
         * 更新半成品及其配料
         * @param s 半成品
         * @param operator 操作人
         * @return 影响行数
         */
        s.setUpdateBy(operator);
        s.setUpdateTime(LocalDateTime.now());
        // 保障 orderIndex 非空：若未传递，则沿用当前库中的值；仍缺失则按同品类末尾
        try {
            if (s.getOrderIndex() == null) {
                SemiFinished current = semiFinishedMapper.selectById(s.getId());
                Integer oi = (current != null ? current.getOrderIndex() : null);
                if (oi == null) {
                    try {
                        Integer max = (s.getCategoryId() != null) ? semiFinishedMapper.selectMaxOrderIndex(s.getCategoryId()) : -1;
                        oi = ((max == null) ? -1 : max) + 1;
                    } catch (Exception ignore) { oi = 0; }
                }
                s.setOrderIndex(oi);
            }
        } catch (Exception ignore) {
            if (s.getOrderIndex() == null) s.setOrderIndex(0);
        }
        try {
            int rows = semiFinishedMapper.update(s);
            semiFinishedMapper.deleteIngredientsBySemiId(s.getId());
            if (s.getIngredients() != null && !s.getIngredients().isEmpty()) {
                java.util.List<SemiFinishedIngredient> items = new java.util.ArrayList<>();
                for (SemiFinishedIngredient i : s.getIngredients()) {
                    if (i == null || i.getMaterialId() == null) continue;
                    i.setSemiId(s.getId());
                    if (i.getWeightGram() == null) i.setWeightGram(java.math.BigDecimal.ZERO);
                    Double lr = i.getLossRate();
                    if (lr == null) lr = 0d;
                    if (lr < 0d) lr = 0d; if (lr > 100d) lr = 100d;
                    i.setLossRate(lr);
                    items.add(i);
                }
                if (!items.isEmpty()) semiFinishedMapper.batchInsertIngredients(items);
            }
            return rows;
        } catch (Exception e) {
            log.error("Update semi-finished error id={}", s.getId(), e);
            throw new BusinessException("更新半成品失败", e);
        }
    }

    public int delete(Long id) { return semiFinishedMapper.deleteById(id); }

    public int batchUpdateOrder(List<SemiFinished> items) { return semiFinishedMapper.batchUpdateOrder(items); }

    public byte[] exportSemiFinished(Long categoryId, String keyword) {
        /**
         * 导出半成品列表为Excel
         * @param categoryId 品类ID
         * @param keyword 关键字
         * @return 二进制文件内容
         */
        java.util.List<SemiFinished> base = semiFinishedMapper.selectList(categoryId, keyword);
        java.util.List<java.util.List<SemiFinishedIngredient>> ingAll = new java.util.ArrayList<>();
        int max = 0;
        for (SemiFinished s : base) {
            java.util.List<SemiFinishedIngredient> ings = semiFinishedMapper.selectIngredients(s.getId());
            ingAll.add(ings);
            if (ings != null && ings.size() > max) max = ings.size();
        }
        org.apache.poi.xssf.usermodel.XSSFWorkbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
        org.apache.poi.xssf.usermodel.XSSFSheet sheet = wb.createSheet("半成品");
        org.apache.poi.xssf.usermodel.XSSFRow header = sheet.createRow(0);
        java.util.List<String> hs = new java.util.ArrayList<>();
        hs.add("序号"); hs.add("品类"); hs.add("名称"); hs.add("成本(元)");
        for (int i = 1; i <= max; i++) { hs.add("配料" + i + "名称"); hs.add("配料" + i + "成本(元)"); hs.add("配料" + i + "重量(g)"); hs.add("配料" + i + "损耗率(%)"); }
        for (int i = 0; i < hs.size(); i++) header.createCell(i).setCellValue(hs.get(i));
        int r = 1; int seq = 1;
        for (int idx = 0; idx < base.size(); idx++) {
            SemiFinished s = base.get(idx);
            java.util.List<SemiFinishedIngredient> ings = ingAll.get(idx);
            org.apache.poi.xssf.usermodel.XSSFRow row = sheet.createRow(r++);
            String catName = null;
            try { com.yuuusana.yuuusana.domain.Category c = categoryMapper.selectById(s.getCategoryId()); catName = c != null ? c.getName() : null; } catch (Exception ignore) {}
            java.math.BigDecimal total = java.math.BigDecimal.ZERO;
            int col = 0;
            row.createCell(col++).setCellValue(seq++);
            row.createCell(col++).setCellValue(catName == null ? "-" : catName);
            row.createCell(col++).setCellValue(s.getName() == null ? "-" : s.getName());
            int startCostCol = col; // placeholder for total cost after compute
            row.createCell(col++).setCellValue(0d);
            for (int i = 0; i < max; i++) {
                String name = "-"; java.math.BigDecimal cost = java.math.BigDecimal.ZERO; java.math.BigDecimal wg = java.math.BigDecimal.ZERO; double loss = 0d;
                if (ings != null && i < ings.size()) {
                    SemiFinishedIngredient ing = ings.get(i);
                    wg = ing.getWeightGram() == null ? java.math.BigDecimal.ZERO : ing.getWeightGram();
                    loss = ing.getLossRate() == null ? 0d : ing.getLossRate();
                    try {
                        com.yuuusana.yuuusana.domain.Material m = materialMapper.selectById(ing.getMaterialId());
                        name = m != null && m.getName() != null ? m.getName() : name;
                        java.math.BigDecimal price = (m != null && m.getPurchasePrice() != null) ? m.getPurchasePrice() : java.math.BigDecimal.ZERO;
                        int pack = (m != null && m.getWeightGram() != null) ? m.getWeightGram() : 0;
                        java.math.BigDecimal gram = (pack > 0) ? price.divide(new java.math.BigDecimal(pack), 8, java.math.RoundingMode.HALF_UP) : java.math.BigDecimal.ZERO;
                        java.math.BigDecimal eff = (loss >= 100d) ? java.math.BigDecimal.ZERO : wg.divide(new java.math.BigDecimal(1d - (loss / 100d)), 8, java.math.RoundingMode.HALF_UP);
                        cost = gram.multiply(eff).setScale(4, java.math.RoundingMode.HALF_UP);
                        total = total.add(cost);
                    } catch (Exception ignore) {}
                }
                row.createCell(col++).setCellValue(name);
                row.createCell(col++).setCellValue(cost.doubleValue());
                row.createCell(col++).setCellValue(wg.doubleValue());
                row.createCell(col++).setCellValue(loss);
            }
            row.getCell(startCostCol).setCellValue(total.setScale(4, java.math.RoundingMode.HALF_UP).doubleValue());
        }
        try {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            wb.write(out);
            wb.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessException("导出失败", e);
        }
    }
}
