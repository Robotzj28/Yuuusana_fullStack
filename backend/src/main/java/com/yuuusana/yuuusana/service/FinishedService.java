package com.yuuusana.yuuusana.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.yuuusana.yuuusana.domain.Finished;
import com.yuuusana.yuuusana.domain.FinishedIngredient;
import com.yuuusana.yuuusana.exception.BusinessException;
import com.yuuusana.yuuusana.mapper.FinishedMapper;
import com.yuuusana.yuuusana.mapper.MaterialMapper;
import com.yuuusana.yuuusana.mapper.SemiFinishedMapper;
import com.yuuusana.yuuusana.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class FinishedService {
    private final FinishedMapper finishedMapper;
    private final MaterialMapper materialMapper;
    private final SemiFinishedMapper semiFinishedMapper;
    private final CategoryMapper categoryMapper;

    public PageInfo<Finished> list(Long categoryId, String keyword, int pageNum, int pageSize) {
        /**
         * 分页查询成品列表
         * @param categoryId 品类ID
         * @param keyword 关键字
         * @param pageNum 页码
         * @param pageSize 每页数量
         * @return 分页对象
         */
        PageHelper.startPage(pageNum, pageSize);
        List<Finished> list = finishedMapper.selectList(categoryId, keyword);
        return PageInfo.of(list);
    }

    public Finished get(Long id) {
        /**
         * 查询成品详情（含配料）
         * @param id 成品ID
         * @return 详情
         */
        Finished f = finishedMapper.selectById(id);
        if (f != null) {
            f.setIngredients(finishedMapper.selectIngredients(id));
        }
        return f;
    }

    public int create(Finished f, String operator) {
        /**
         * 新增成品并设置默认排序索引
         * @param f 成品
         * @param operator 操作人
         * @return 影响行数
         */
        f.setCreateBy(operator);
        f.setCreateTime(LocalDateTime.now());
        f.setUpdateBy(operator);
        f.setUpdateTime(LocalDateTime.now());
        f.setIsDeleted(0);
        try {
            Integer max = (f.getCategoryId() != null) ? finishedMapper.selectMaxOrderIndex(f.getCategoryId()) : -1;
            f.setOrderIndex(((max == null) ? -1 : max) + 1);
        } catch (Exception e) {
            f.setOrderIndex(0);
        }
        try {
            int rows = finishedMapper.insert(f);
            if (rows > 0 && f.getIngredients() != null && !f.getIngredients().isEmpty()) {
                for (FinishedIngredient i : f.getIngredients()) { i.setFinishedId(f.getId()); }
                finishedMapper.batchInsertIngredients(f.getIngredients());
            }
            return rows;
        } catch (Exception e) {
            log.error("Create finished error name={} categoryId={}", f.getName(), f.getCategoryId(), e);
            throw new BusinessException("创建成品失败", e);
        }
    }

    public int update(Finished f, String operator) {
        /**
         * 更新成品及其配料
         * @param f 成品
         * @param operator 操作人
         * @return 影响行数
         */
        f.setUpdateBy(operator);
        f.setUpdateTime(LocalDateTime.now());
        try {
            int rows = finishedMapper.update(f);
            finishedMapper.deleteIngredientsByFinishedId(f.getId());
            if (f.getIngredients() != null && !f.getIngredients().isEmpty()) {
                for (FinishedIngredient i : f.getIngredients()) { i.setFinishedId(f.getId()); }
                finishedMapper.batchInsertIngredients(f.getIngredients());
            }
            return rows;
        } catch (Exception e) {
            log.error("Update finished error id={}", f.getId(), e);
            throw new BusinessException("更新成品失败", e);
        }
    }

    public int delete(Long id) { return finishedMapper.deleteById(id); }

    public int batchUpdateOrder(List<Finished> items) { return finishedMapper.batchUpdateOrder(items); }

    public byte[] exportFinished(Long categoryId, String keyword) {
        /**
         * 导出成品列表为Excel
         * @param categoryId 品类ID
         * @param keyword 关键字
         * @return 二进制文件内容
         */
        java.util.List<Finished> base = finishedMapper.selectList(categoryId, keyword);
        java.util.List<java.util.List<FinishedIngredient>> ingAll = new java.util.ArrayList<>();
        int max = 0;
        for (Finished f : base) {
            java.util.List<FinishedIngredient> ings = finishedMapper.selectIngredients(f.getId());
            ingAll.add(ings);
            if (ings != null && ings.size() > max) max = ings.size();
        }
        org.apache.poi.xssf.usermodel.XSSFWorkbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
        org.apache.poi.xssf.usermodel.XSSFSheet sheet = wb.createSheet("成品");
        org.apache.poi.xssf.usermodel.XSSFRow header = sheet.createRow(0);
        java.util.List<String> hs = new java.util.ArrayList<>();
        hs.add("序号"); hs.add("品类"); hs.add("名称"); hs.add("售价(元)"); hs.add("成本(元)"); hs.add("成本率");
        for (int i = 1; i <= max; i++) { hs.add("配料" + i + "名称"); hs.add("配料" + i + "类型"); hs.add("配料" + i + "成本(元)"); hs.add("配料" + i + "重量(g)"); hs.add("配料" + i + "损耗率(%)"); }
        for (int i = 0; i < hs.size(); i++) header.createCell(i).setCellValue(hs.get(i));
        int r = 1; int seq = 1;
        for (int idx = 0; idx < base.size(); idx++) {
            Finished f = base.get(idx);
            java.util.List<FinishedIngredient> ings = ingAll.get(idx);
            org.apache.poi.xssf.usermodel.XSSFRow row = sheet.createRow(r++);
            String catName = null;
            try { com.yuuusana.yuuusana.domain.Category c = categoryMapper.selectById(f.getCategoryId()); catName = c != null ? c.getName() : null; } catch (Exception ignore) {}
            java.math.BigDecimal totalCost = java.math.BigDecimal.ZERO;
            int col = 0;
            row.createCell(col++).setCellValue(seq++);
            row.createCell(col++).setCellValue(catName == null ? "-" : catName);
            row.createCell(col++).setCellValue(f.getName() == null ? "-" : f.getName());
            java.math.BigDecimal price = f.getPrice() == null ? java.math.BigDecimal.ZERO : f.getPrice();
            row.createCell(col++).setCellValue(price.doubleValue());
            int startCostCol = col; row.createCell(col++).setCellValue(0d); // placeholder for total cost
            int startRateCol = col; row.createCell(col++).setCellValue(0d); // placeholder for rate
            for (int i = 0; i < max; i++) {
                String name = "-"; String type = "-"; java.math.BigDecimal cost = java.math.BigDecimal.ZERO; java.math.BigDecimal wg = java.math.BigDecimal.ZERO; double loss = 0d;
                if (ings != null && i < ings.size()) {
                    FinishedIngredient ing = ings.get(i);
                    wg = ing.getWeightGram() == null ? java.math.BigDecimal.ZERO : ing.getWeightGram();
                    loss = ing.getLossRate() == null ? 0d : ing.getLossRate();
                    if ("material".equalsIgnoreCase(ing.getRefType())) {
                        type = "原材料";
                        try {
                            com.yuuusana.yuuusana.domain.Material m = materialMapper.selectById(ing.getRefId());
                            name = m != null && m.getName() != null ? m.getName() : name;
                            java.math.BigDecimal p = (m != null && m.getPurchasePrice() != null) ? m.getPurchasePrice() : java.math.BigDecimal.ZERO;
                            int pack = (m != null && m.getWeightGram() != null) ? m.getWeightGram() : 0;
                            java.math.BigDecimal gram = (pack > 0) ? p.divide(new java.math.BigDecimal(pack), 8, java.math.RoundingMode.HALF_UP) : java.math.BigDecimal.ZERO;
                            java.math.BigDecimal eff = (loss >= 100d) ? java.math.BigDecimal.ZERO : wg.divide(new java.math.BigDecimal(1d - (loss / 100d)), 8, java.math.RoundingMode.HALF_UP);
                            cost = gram.multiply(eff).setScale(4, java.math.RoundingMode.HALF_UP);
                            totalCost = totalCost.add(cost);
                        } catch (Exception ignore) {}
                    } else if ("semi".equalsIgnoreCase(ing.getRefType())) {
                        type = "半成品";
                        try {
                            java.util.List<com.yuuusana.yuuusana.domain.SemiFinishedIngredient> sIng = semiFinishedMapper.selectIngredients(ing.getRefId());
                            java.math.BigDecimal semiTotalCost = java.math.BigDecimal.ZERO;
                            java.math.BigDecimal semiEffGrams = java.math.BigDecimal.ZERO;
                            for (com.yuuusana.yuuusana.domain.SemiFinishedIngredient si : sIng) {
                                com.yuuusana.yuuusana.domain.Material m = materialMapper.selectById(si.getMaterialId());
                                java.math.BigDecimal p = (m != null && m.getPurchasePrice() != null) ? m.getPurchasePrice() : java.math.BigDecimal.ZERO;
                                int pack = (m != null && m.getWeightGram() != null) ? m.getWeightGram() : 0;
                                java.math.BigDecimal gram = (pack > 0) ? p.divide(new java.math.BigDecimal(pack), 8, java.math.RoundingMode.HALF_UP) : java.math.BigDecimal.ZERO;
                                double l = si.getLossRate() == null ? 0d : si.getLossRate();
                                java.math.BigDecimal w = si.getWeightGram() == null ? java.math.BigDecimal.ZERO : si.getWeightGram();
                                java.math.BigDecimal eff = (l >= 100d) ? java.math.BigDecimal.ZERO : w.divide(new java.math.BigDecimal(1d - (l / 100d)), 8, java.math.RoundingMode.HALF_UP);
                                semiTotalCost = semiTotalCost.add(gram.multiply(eff));
                                semiEffGrams = semiEffGrams.add(eff);
                            }
                            java.math.BigDecimal semiGramPrice = (semiEffGrams.compareTo(java.math.BigDecimal.ZERO) > 0)
                                    ? semiTotalCost.divide(semiEffGrams, 8, java.math.RoundingMode.HALF_UP)
                                    : java.math.BigDecimal.ZERO;
                            java.math.BigDecimal effUse = (loss >= 100d) ? java.math.BigDecimal.ZERO : wg.divide(new java.math.BigDecimal(1d - (loss / 100d)), 8, java.math.RoundingMode.HALF_UP);
                            cost = semiGramPrice.multiply(effUse).setScale(4, java.math.RoundingMode.HALF_UP);
                            totalCost = totalCost.add(cost);
                            // 填名称
                            com.yuuusana.yuuusana.domain.SemiFinished semi = semiFinishedMapper.selectById(ing.getRefId());
                            if (semi != null && semi.getName() != null) name = semi.getName();
                        } catch (Exception ignore) {}
                    }
                }
                row.createCell(col++).setCellValue(name);
                row.createCell(col++).setCellValue(type);
                row.createCell(col++).setCellValue(cost.doubleValue());
                row.createCell(col++).setCellValue(wg.doubleValue());
                row.createCell(col++).setCellValue(loss);
            }
            // 写总成本与成本率
            row.getCell(startCostCol).setCellValue(totalCost.setScale(4, java.math.RoundingMode.HALF_UP).doubleValue());
            double rate = (price.compareTo(java.math.BigDecimal.ZERO) > 0)
                    ? totalCost.divide(price, 8, java.math.RoundingMode.HALF_UP).doubleValue()
                    : 0d;
            row.getCell(startRateCol).setCellValue(rate);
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
