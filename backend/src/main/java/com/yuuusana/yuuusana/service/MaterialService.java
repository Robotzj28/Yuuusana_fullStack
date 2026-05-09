package com.yuuusana.yuuusana.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.yuuusana.yuuusana.domain.Material;
import com.yuuusana.yuuusana.exception.BusinessException;
import com.yuuusana.yuuusana.mapper.MaterialMapper;
import com.yuuusana.yuuusana.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MaterialService {
    private final MaterialMapper materialMapper;
    private final CategoryMapper categoryMapper;

    public PageInfo<Material> list(Long categoryId, String keyword, int pageNum, int pageSize) {
        /**
         * 分页查询原材料列表
         * @param categoryId 品类ID
         * @param keyword 关键字
         * @param pageNum 页码
         * @param pageSize 每页数量
         * @return 分页对象
         */
        PageHelper.startPage(pageNum, pageSize);
        List<Material> list = materialMapper.selectList(categoryId, keyword);
        return PageInfo.of(list);
    }

    public Material get(Long id) { return materialMapper.selectById(id); }

    public int create(Material m, String operator) {
        /**
         * 新增原材料并设置默认排序索引
         * @param m 原材料
         * @param operator 操作人
         * @return 影响行数
         */
        m.setCreateBy(operator);
        m.setCreateTime(LocalDateTime.now());
        m.setUpdateBy(operator);
        m.setUpdateTime(LocalDateTime.now());
        m.setIsDeleted(0);
        Integer max = 0;
        try {
            if (m.getCategoryId() != null) {
                Integer val = materialMapper.selectMaxOrderIndex(m.getCategoryId());
                max = (val == null ? -1 : val);
            }
            m.setOrderIndex(max + 1);
        } catch (Exception e) {
            m.setOrderIndex(0);
        }
        try {
            return materialMapper.insert(m);
        } catch (Exception e) {
            log.error("Create material error name={} categoryId={}", m.getName(), m.getCategoryId(), e);
            throw new BusinessException("创建原材料失败", e);
        }
    }

    public int update(Material m, String operator) {
        /**
         * 更新原材料
         * @param m 原材料
         * @param operator 操作人
         * @return 影响行数
         */
        m.setUpdateBy(operator);
        m.setUpdateTime(LocalDateTime.now());
        try {
            return materialMapper.update(m);
        } catch (Exception e) {
            log.error("Update material error id={}", m.getId(), e);
            throw new BusinessException("更新原材料失败", e);
        }
    }

    public int delete(Long id) { return materialMapper.deleteById(id); }

    public int batchUpdateOrder(List<Material> items) { return materialMapper.batchUpdateOrder(items); }

    public ImportResult importMaterials(MultipartFile file, String policy) {
        /**
         * 批量导入原材料
         * @param file Excel文件
         * @param policy 重复策略（skip/overwrite/merge）
         * @return 导入统计结果
         */
        ImportResult result = new ImportResult();
        result.setSuccess(0); result.setFailed(0); result.setFailures(new java.util.ArrayList<>());
        if (file == null || file.isEmpty()) { throw new BusinessException("文件为空"); }
        try (java.io.InputStream in = file.getInputStream()) {
            org.apache.poi.xssf.usermodel.XSSFWorkbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook(in);
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = wb.getSheetAt(0);
            java.util.Map<String, Integer> idx = new java.util.HashMap<>();
            org.apache.poi.xssf.usermodel.XSSFRow header = sheet.getRow(0);
            for (int c = 0; c < header.getLastCellNum(); c++) {
                String raw = null;
                try { raw = header.getCell(c).getStringCellValue(); } catch (Exception ignore) {}
                if (raw == null) continue;
                String key = normalizeHeader(raw);
                if (key != null && !key.isEmpty()) idx.put(key, c);
            }
            int r = 1;
            while (true) {
                org.apache.poi.xssf.usermodel.XSSFRow row = sheet.getRow(r);
                if (row == null) break;
                try {
                    Long categoryId = null;
                    String name = getString(row, idx.get("name"));
                    String brandModel = getString(row, idx.get("brandmodel"));
                    if (idx.containsKey("categoryid")) {
                        String cid = getString(row, idx.get("categoryid"));
                        if (cid != null && !cid.isEmpty()) categoryId = Long.valueOf(cid);
                    } else if (idx.containsKey("category")) {
                        String cname = getString(row, idx.get("category"));
                        if (cname != null && !cname.isEmpty()) {
                            String cnameSan = sanitizeCategoryName(cname);
                            com.yuuusana.yuuusana.domain.Category c = null;
                            if (cnameSan != null && !cnameSan.isEmpty()) {
                                c = categoryMapper.selectByNameAndType(cnameSan, "material");
                            }
                            if (c == null) {
                                Long parsedId = parseLongFromString(cname);
                                if (parsedId != null) {
                                    try {
                                        com.yuuusana.yuuusana.domain.Category byId = categoryMapper.selectById(parsedId);
                                        if (byId != null && "material".equalsIgnoreCase(String.valueOf(byId.getType()))) c = byId;
                                    } catch (Exception ignore) {}
                                }
                            }
                            if (c == null) {
                                try {
                                    java.util.List<com.yuuusana.yuuusana.domain.Category> all = categoryMapper.selectList("material", null);
                                    String normSan = normalizeName(cnameSan == null ? cname : cnameSan);
                                    for (com.yuuusana.yuuusana.domain.Category it : all) {
                                        String ni = normalizeName(String.valueOf(it.getName()));
                                        if (ni.equals(normSan) || ni.contains(normSan) || normSan.contains(ni)) { c = it; break; }
                                    }
                                } catch (Exception ignore) {}
                            }
                            // 如果仍未匹配到品类，尝试自动创建一个同名的原料品类
                            if (c == null && cnameSan != null && !cnameSan.isEmpty()) {
                                try {
                                    com.yuuusana.yuuusana.domain.Category nc = new com.yuuusana.yuuusana.domain.Category();
                                    nc.setName(cnameSan);
                                    nc.setType("material");
                                    nc.setOrderIndex(0);
                                    nc.setCreateBy("import");
                                    nc.setCreateTime(java.time.LocalDateTime.now());
                                    nc.setUpdateBy("import");
                                    nc.setUpdateTime(java.time.LocalDateTime.now());
                                    nc.setIsDeleted(0);
                                    categoryMapper.insert(nc);
                                    c = categoryMapper.selectByNameAndType(cnameSan, "material");
                                } catch (Exception ignore) {}
                            }
                            categoryId = c != null ? c.getId() : null;
                        }
                    }
                    java.math.BigDecimal price = getDecimal(row, idx.get("purchaseprice"));
                    Integer weightGram = getInteger(row, idx.get("weightgram"));
                    if (categoryId == null) throw new RuntimeException("categoryId为空");
                    if (name == null || name.trim().isEmpty()) throw new RuntimeException("name为空");
                    if (price == null || price.compareTo(java.math.BigDecimal.ZERO) <= 0) throw new RuntimeException("采购价无效");
                    if (weightGram == null || weightGram <= 0) throw new RuntimeException("重量无效");

                    Material existing = materialMapper.selectByUnique(categoryId, name.trim(), brandModel);
                    if (existing != null) {
                        if ("overwrite".equalsIgnoreCase(policy) || "merge".equalsIgnoreCase(policy)) {
                            existing.setPurchasePrice(price);
                            existing.setWeightGram(weightGram);
                            existing.setUpdateBy("import");
                            existing.setUpdateTime(java.time.LocalDateTime.now());
                            materialMapper.update(existing);
                            result.success++;
                        } else {
                            // skip
                            result.failed++;
                            result.failures.add(new Failure(r + 1, "重复，已跳过"));
                        }
                    } else {
                        Material m = new Material();
                        m.setCategoryId(categoryId);
                        m.setName(name.trim());
                        m.setBrandModel(brandModel);
                        m.setPurchasePrice(price);
                        m.setWeightGram(weightGram);
                        // orderIndex: 末尾
                        Integer max = materialMapper.selectMaxOrderIndex(categoryId);
                        m.setOrderIndex((max == null ? -1 : max) + 1);
                        m.setCreateBy("import"); m.setCreateTime(java.time.LocalDateTime.now());
                        m.setUpdateBy("import"); m.setUpdateTime(java.time.LocalDateTime.now());
                        m.setIsDeleted(0);
                        materialMapper.insert(m);
                        result.success++;
                    }
                } catch (Exception exRow) {
                    log.error("Import material row={} error", r + 1, exRow);
                    result.failed++;
                    result.failures.add(new Failure(r + 1, exRow.getMessage()));
                }
                r++;
            }
        } catch (Exception e) {
            log.error("Import materials failed", e);
            throw new BusinessException("导入失败", e);
        }
        return result;
    }

    private String normalizeHeader(String s) {
        String k = (s == null ? "" : s).trim().toLowerCase();
        if (k.isEmpty()) return k;
        switch (k) {
            case "名称": case "原料名称": case "商品名称": case "name": case "材料名称": case "配料名称": case "原料": case "材料":
                return "name";
            case "品牌型号": case "brandmodel": case "品牌": case "型号":
                return "brandmodel";
            case "品类id": case "分类id": case "categoryid": case "品类id(数字)": case "品类id（数字）": case "品类id(数值)":
                return "categoryid";
            case "品类": case "类别": case "分类": case "category": case "种类":
                return "category";
            case "采购价": case "采购价(元)": case "price": case "purchaseprice": case "单价": case "进价": case "成本价": case "价格":
                return "purchaseprice";
            case "重量": case "重量(g)": case "weight": case "weightgram": case "克重": case "净重": case "规格":
                return "weightgram";
            case "序号": case "serial":
                return "serial";
            case "克单价": case "克单价(元)": case "gramprice":
                return "gramprice";
            default:
                return k;
        }
    }

    private String sanitizeCategoryName(String s) {
        if (s == null) return null;
        String t = s.trim();
        // 去除前导数字与空格，如 "1 油蛋奶" -> "油蛋奶"
        t = t.replaceFirst("^[\\s]*[0-9]+[\\s]*", "");
        return t.trim();
    }
    private Long parseLongFromString(String s) {
        if (s == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)").matcher(s);
        if (m.find()) {
            try { return Long.valueOf(m.group(1)); } catch (Exception ignore) { return null; }
        }
        return null;
    }
    private String normalizeName(String s) {
        if (s == null) return "";
        return s.trim().toLowerCase();
    }

    private String getString(org.apache.poi.xssf.usermodel.XSSFRow row, Integer idx) {
        if (idx == null) return null;
        org.apache.poi.xssf.usermodel.XSSFCell cell = row.getCell(idx);
        if (cell == null) return null;
        org.apache.poi.ss.usermodel.DataFormatter df = new org.apache.poi.ss.usermodel.DataFormatter(true);
        String s;
        try { s = df.formatCellValue(cell); } catch (Exception e) { s = null; }
        if (s == null || s.trim().isEmpty()) {
            try {
                cell.setCellType(org.apache.poi.ss.usermodel.CellType.STRING);
                s = cell.getStringCellValue();
            } catch (Exception ignore) {}
        }
        return s == null ? null : s.trim();
    }
    private java.math.BigDecimal getDecimal(org.apache.poi.xssf.usermodel.XSSFRow row, Integer idx) {
        if (idx == null) return null;
        org.apache.poi.xssf.usermodel.XSSFCell cell = row.getCell(idx);
        if (cell == null) return null;
        try {
            double v = cell.getNumericCellValue();
            return java.math.BigDecimal.valueOf(v).setScale(2, java.math.RoundingMode.HALF_UP);
        } catch (Exception e) {
            try {
                String s = getString(row, idx);
                if (s == null || s.isEmpty()) return null;
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("([0-9]+(?:\\.[0-9]+)?)").matcher(s);
                if (m.find()) s = m.group(1);
                return new java.math.BigDecimal(s);
            } catch (Exception ex) { return null; }
        }
    }
    private Integer getInteger(org.apache.poi.xssf.usermodel.XSSFRow row, Integer idx) {
        if (idx == null) return null;
        org.apache.poi.xssf.usermodel.XSSFCell cell = row.getCell(idx);
        if (cell == null) return null;
        try { return (int) Math.round(cell.getNumericCellValue()); } catch (Exception e) {
            try {
                String s = getString(row, idx);
                if (s == null || s.isEmpty()) return null;
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("([0-9]+)").matcher(s);
                if (m.find()) s = m.group(1);
                return Integer.valueOf(s);
            } catch (Exception ex) { return null; }
        }
    }

    public static class ImportResult {
        private int success;
        private int failed;
        private java.util.List<Failure> failures;
        public int getSuccess() { return success; }
        public void setSuccess(int success) { this.success = success; }
        public int getFailed() { return failed; }
        public void setFailed(int failed) { this.failed = failed; }
        public java.util.List<Failure> getFailures() { return failures; }
        public void setFailures(java.util.List<Failure> failures) { this.failures = failures; }
    }
    public static class Failure {
        private int row;
        private String reason;
        public Failure() {}
        public Failure(int row, String reason) { this.row = row; this.reason = reason; }
        public int getRow() { return row; }
        public void setRow(int row) { this.row = row; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public byte[] exportMaterials(Long categoryId, String keyword) {
        /**
         * 导出原材料列表为Excel
         * @param categoryId 品类ID
         * @param keyword 关键字
         * @return 二进制文件内容
         */
        java.util.List<Material> list = materialMapper.selectList(categoryId, keyword);
        org.apache.poi.xssf.usermodel.XSSFWorkbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
        org.apache.poi.xssf.usermodel.XSSFSheet sheet = wb.createSheet("原材料");
        org.apache.poi.xssf.usermodel.XSSFRow header = sheet.createRow(0);
        String[] hs = new String[]{"序号","品类","名称","品牌型号","采购价(元)","重量(g)","克单价(元)"};
        for (int i = 0; i < hs.length; i++) header.createCell(i).setCellValue(hs[i]);
        int r = 1; int idx = 1;
        for (Material m : list) {
            org.apache.poi.xssf.usermodel.XSSFRow row = sheet.createRow(r++);
            String catName = null;
            try {
                com.yuuusana.yuuusana.domain.Category c = categoryMapper.selectById(m.getCategoryId());
                catName = c != null ? c.getName() : null;
            } catch (Exception ignore) {}
            java.math.BigDecimal price = m.getPurchasePrice() == null ? java.math.BigDecimal.ZERO : m.getPurchasePrice();
            int wg = m.getWeightGram() == null ? 0 : m.getWeightGram();
            java.math.BigDecimal gram = (wg > 0) ? price.divide(new java.math.BigDecimal(wg), 4, java.math.RoundingMode.HALF_UP) : java.math.BigDecimal.ZERO;
            row.createCell(0).setCellValue(idx++);
            row.createCell(1).setCellValue(catName == null ? "-" : catName);
            row.createCell(2).setCellValue(m.getName() == null ? "-" : m.getName());
            row.createCell(3).setCellValue(m.getBrandModel() == null ? "-" : m.getBrandModel());
            row.createCell(4).setCellValue(price.doubleValue());
            row.createCell(5).setCellValue(wg);
            row.createCell(6).setCellValue(gram.doubleValue());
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
