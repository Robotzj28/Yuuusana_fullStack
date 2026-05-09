package com.yuuusana.yuuusana.web;

import com.github.pagehelper.PageInfo;
import com.yuuusana.yuuusana.common.AjaxResult;
import com.yuuusana.yuuusana.common.TableDataInfo;
import com.yuuusana.yuuusana.domain.Category;
import com.yuuusana.yuuusana.service.CategoryService;
import com.yuuusana.yuuusana.web.dto.CategoryOrderRequest;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryService categoryService;

    @GetMapping
    /**
     * 分页查询品类列表
     * @param type 品类类型（product/material/semi）
     * @param keyword 名称关键字
     * @param pageNum 页码
     * @param pageSize 每页数量
     * @return 表格数据（rows/total）
     */
    public TableDataInfo<Category> list(@RequestParam(required = false) String type,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(defaultValue = "1") Integer pageNum,
                                        @RequestParam(defaultValue = "10") Integer pageSize) {
        PageInfo<Category> page = categoryService.list(type, keyword, pageNum, pageSize);
        return new TableDataInfo<>(page.getTotal(), page.getList());
    }

    @GetMapping("/{id}")
    /**
     * 查询品类详情
     * @param id 品类ID
     * @return 详情
     */
    public AjaxResult get(@PathVariable Long id) { return AjaxResult.success(categoryService.get(id)); }

    @PostMapping
    /**
     * 新增品类
     * @param c 请求体
     * @return 成功响应
     */
    public AjaxResult create(@Valid @RequestBody Category c) { categoryService.create(c, "system"); return AjaxResult.success(); }

    @PutMapping("/{id}")
    /**
     * 更新品类
     * @param id 品类ID
     * @param c 请求体
     * @return 成功响应
     */
    public AjaxResult update(@PathVariable Long id, @Valid @RequestBody Category c) { c.setId(id); categoryService.update(c, "system"); return AjaxResult.success(); }

    @DeleteMapping("/{id}")
    /**
     * 删除品类（软删）
     * @param id 品类ID
     * @return 成功响应
     */
    public AjaxResult delete(@PathVariable Long id) { categoryService.delete(id); return AjaxResult.success(); }

    @PostMapping("/order")
    /**
     * 保存品类显示顺序
     * @param req 请求体：{type, items:[{categoryId, orderIndex}]}
     * @return 成功或错误响应
     */
    public AjaxResult updateOrder(@RequestBody CategoryOrderRequest req) {
        if (req == null || req.getItems() == null) return AjaxResult.error("参数错误");
        try {
            List<Category> items = new java.util.ArrayList<>();
            for (CategoryOrderRequest.Item it : req.getItems()) {
                Category c = new Category();
                c.setId(it.getCategoryId());
                c.setOrderIndex(it.getOrderIndex());
                items.add(c);
            }
            categoryService.batchUpdateOrderById(items);
            return AjaxResult.success();
        } catch (Exception e) {
            return AjaxResult.error("保存顺序失败");
        }
    }
}
