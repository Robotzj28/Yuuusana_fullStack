package com.yuuusana.yuuusana.web;

import com.github.pagehelper.PageInfo;
import com.yuuusana.yuuusana.common.AjaxResult;
import com.yuuusana.yuuusana.common.TableDataInfo;
import com.yuuusana.yuuusana.domain.Material;
import com.yuuusana.yuuusana.service.MaterialService;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ContentDisposition;
import java.nio.charset.StandardCharsets;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/materials")
@RequiredArgsConstructor
public class MaterialController {
    private final MaterialService materialService;

    @GetMapping
    /**
     * 分页查询原材料列表
     * @param categoryId 品类ID
     * @param keyword 关键字（名称/品牌型号）
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @return 表格数据（rows/total）
     */
    public TableDataInfo<Material> list(@RequestParam(required = false) Long categoryId,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(defaultValue = "1") Integer pageNum,
                                        @RequestParam(defaultValue = "10") Integer pageSize) {
        PageInfo<Material> page = materialService.list(categoryId, keyword, pageNum, pageSize);
        return new TableDataInfo<>(page.getTotal(), page.getList());
    }

    @GetMapping("/{id}")
    /**
     * 查询原材料详情
     * @param id 原材料ID
     * @return 详情
     */
    public AjaxResult get(@PathVariable Long id) { return AjaxResult.success(materialService.get(id)); }

    @PostMapping
    /**
     * 新增原材料
     * @param m 请求体
     * @return 成功响应
     */
    public AjaxResult create(@Valid @RequestBody Material m) { materialService.create(m, "system"); return AjaxResult.success(); }

    @PutMapping("/{id}")
    /**
     * 更新原材料
     * @param id 原材料ID
     * @param m 请求体
     * @return 成功响应
     */
    public AjaxResult update(@PathVariable Long id, @Valid @RequestBody Material m) { m.setId(id); materialService.update(m, "system"); return AjaxResult.success(); }

    @DeleteMapping("/{id}")
    /**
     * 删除原材料（软删）
     * @param id 原材料ID
     * @return 成功响应
     */
    public AjaxResult delete(@PathVariable Long id) { materialService.delete(id); return AjaxResult.success(); }

    @PostMapping("/reorder")
    /**
     * 保存原材料列表顺序
     * @param items 列表顺序项集合
     * @return 成功响应
     */
    public AjaxResult reorder(@RequestBody List<Material> items) { materialService.batchUpdateOrder(items); return AjaxResult.success(); }

    @PostMapping("/import")
    /**
     * 批量导入原材料（Excel）
     * @param file 文件
     * @param duplicatePolicy 重复策略（skip/overwrite/merge）
     * @return 导入统计
     */
    public AjaxResult importMaterials(@RequestParam("file") MultipartFile file,
                                      @RequestParam(value = "duplicatePolicy", required = false, defaultValue = "skip") String duplicatePolicy) {
        MaterialService.ImportResult res = materialService.importMaterials(file, duplicatePolicy);
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("success", res.getSuccess());
        data.put("failed", res.getFailed());
        data.put("failures", res.getFailures());
        return AjaxResult.success(data);
    }

    @GetMapping("/export")
    /**
     * 导出原材料列表（Excel）
     * @param categoryId 品类ID
     * @param keyword 关键字
     * @return 文件流响应
     */
    public ResponseEntity<byte[]> export(@RequestParam(value = "categoryId", required = false) Long categoryId,
                                         @RequestParam(value = "keyword", required = false) String keyword) {
        byte[] bytes = materialService.exportMaterials(categoryId, keyword);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        String today = java.time.LocalDate.now().toString();
        headers.setContentDisposition(ContentDisposition.attachment().filename("原材料列表-" + today + ".xlsx", StandardCharsets.UTF_8).build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
