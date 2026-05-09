package com.yuuusana.yuuusana.web;

import com.github.pagehelper.PageInfo;
import com.yuuusana.yuuusana.common.AjaxResult;
import com.yuuusana.yuuusana.common.TableDataInfo;
import com.yuuusana.yuuusana.domain.Finished;
import com.yuuusana.yuuusana.service.FinishedService;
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
@RequestMapping("/finished")
@RequiredArgsConstructor
public class FinishedController {
    private final FinishedService finishedService;

    @GetMapping
    /**
     * 分页查询成品列表
     * @param categoryId 品类ID
     * @param keyword 关键字
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @return 表格数据
     */
    public TableDataInfo<Finished> list(@RequestParam(required = false) Long categoryId,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(defaultValue = "1") Integer pageNum,
                                        @RequestParam(defaultValue = "10") Integer pageSize) {
        PageInfo<Finished> page = finishedService.list(categoryId, keyword, pageNum, pageSize);
        return new TableDataInfo<>(page.getTotal(), page.getList());
    }

    @GetMapping("/{id}")
    /**
     * 查询成品详情（含配料）
     * @param id 成品ID
     * @return 详情
     */
    public AjaxResult get(@PathVariable Long id) { return AjaxResult.success(finishedService.get(id)); }

    @PostMapping
    /**
     * 新增成品
     * @param f 请求体
     * @return 成功响应
     */
    public AjaxResult create(@Valid @RequestBody Finished f) { finishedService.create(f, "system"); return AjaxResult.success(); }

    @PutMapping("/{id}")
    /**
     * 更新成品
     * @param id 成品ID
     * @param f 请求体
     * @return 成功响应
     */
    public AjaxResult update(@PathVariable Long id, @Valid @RequestBody Finished f) { f.setId(id); finishedService.update(f, "system"); return AjaxResult.success(); }

    @DeleteMapping("/{id}")
    /**
     * 删除成品（软删）
     * @param id 成品ID
     * @return 成功响应
     */
    public AjaxResult delete(@PathVariable Long id) { finishedService.delete(id); return AjaxResult.success(); }

    @PostMapping("/reorder")
    /**
     * 保存成品列表顺序
     * @param items 顺序项集合
     * @return 成功响应
     */
    public AjaxResult reorder(@RequestBody List<Finished> items) { finishedService.batchUpdateOrder(items); return AjaxResult.success(); }

    @GetMapping("/export")
    /**
     * 导出成品列表（Excel）
     * @param categoryId 品类ID
     * @param keyword 关键字
     * @return 文件流响应
     */
    public ResponseEntity<byte[]> export(@RequestParam(value = "categoryId", required = false) Long categoryId,
                                         @RequestParam(value = "keyword", required = false) String keyword) {
        byte[] bytes = finishedService.exportFinished(categoryId, keyword);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        String today = java.time.LocalDate.now().toString();
        headers.setContentDisposition(ContentDisposition.attachment().filename("成品列表-" + today + ".xlsx", StandardCharsets.UTF_8).build());
        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
