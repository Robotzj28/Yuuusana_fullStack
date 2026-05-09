package com.yuuusana.yuuusana.web;

import com.github.pagehelper.PageInfo;
import com.yuuusana.yuuusana.common.AjaxResult;
import com.yuuusana.yuuusana.common.TableDataInfo;
import com.yuuusana.yuuusana.domain.SemiFinished;
import com.yuuusana.yuuusana.service.SemiFinishedService;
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
@RequestMapping("/semi-finished")
@RequiredArgsConstructor
public class SemiFinishedController {
    private final SemiFinishedService semiFinishedService;

    @GetMapping
    /**
     * 分页查询半成品列表
     * @param categoryId 品类ID
     * @param keyword 关键字
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @return 表格数据
     */
    public TableDataInfo<SemiFinished> list(@RequestParam(required = false) Long categoryId,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(defaultValue = "1") Integer pageNum,
                                            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageInfo<SemiFinished> page = semiFinishedService.list(categoryId, keyword, pageNum, pageSize);
        return new TableDataInfo<>(page.getTotal(), page.getList());
    }

    @GetMapping("/{id}")
    /**
     * 查询半成品详情（含配料）
     * @param id 半成品ID
     * @return 详情
     */
    public AjaxResult get(@PathVariable Long id) { return AjaxResult.success(semiFinishedService.get(id)); }

    @PostMapping
    /**
     * 新增半成品
     * @param s 请求体
     * @return 成功响应
     */
    public AjaxResult create(@Valid @RequestBody SemiFinished s) { semiFinishedService.create(s, "system"); return AjaxResult.success(); }

    @PutMapping("/{id}")
    /**
     * 更新半成品
     * @param id 半成品ID
     * @param s 请求体
     * @return 成功响应
     */
    public AjaxResult update(@PathVariable Long id, @Valid @RequestBody SemiFinished s) { s.setId(id); semiFinishedService.update(s, "system"); return AjaxResult.success(); }

    @DeleteMapping("/{id}")
    /**
     * 删除半成品（软删）
     * @param id 半成品ID
     * @return 成功响应
     */
    public AjaxResult delete(@PathVariable Long id) { semiFinishedService.delete(id); return AjaxResult.success(); }

    @PostMapping("/reorder")
    /**
     * 保存半成品顺序
     * @param items 顺序项集合
     * @return 成功响应
     */
    public AjaxResult reorder(@RequestBody List<SemiFinished> items) { semiFinishedService.batchUpdateOrder(items); return AjaxResult.success(); }

    @GetMapping("/export")
    /**
     * 导出半成品列表（Excel）
     * @param categoryId 品类ID
     * @param keyword 关键字
     * @return 文件流响应
     */
    public ResponseEntity<byte[]> export(@RequestParam(value = "categoryId", required = false) Long categoryId,
                                         @RequestParam(value = "keyword", required = false) String keyword) {
        byte[] bytes = semiFinishedService.exportSemiFinished(categoryId, keyword);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("半成品列表.xlsx", StandardCharsets.UTF_8).build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
