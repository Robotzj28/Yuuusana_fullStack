package com.yuuusana.yuuusana.service;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.yuuusana.yuuusana.domain.Category;
import com.yuuusana.yuuusana.exception.BusinessException;
import com.yuuusana.yuuusana.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CategoryService {
    private final CategoryMapper categoryMapper;

    public PageInfo<Category> list(String type, String keyword, int pageNum, int pageSize) {
        /**
         * 分页查询品类列表
         * @param type 品类类型
         * @param keyword 关键字
         * @param pageNum 页码
         * @param pageSize 每页数量
         * @return 分页对象
         */
        PageHelper.startPage(pageNum, pageSize);
        List<Category> list = categoryMapper.selectList(type, keyword);
        return PageInfo.of(list);
    }

    public Category get(Long id) { return categoryMapper.selectById(id); }

    public int create(Category c, String operator) {
        /**
         * 新增品类
         * @param c 品类
         * @param operator 操作人
         * @return 影响行数
         */
        c.setCreateBy(operator);
        c.setCreateTime(LocalDateTime.now());
        c.setUpdateBy(operator);
        c.setUpdateTime(LocalDateTime.now());
        c.setIsDeleted(0);
        if (c.getOrderIndex() == null) {
            c.setOrderIndex(0);
        }
        try {
            return categoryMapper.insert(c);
        } catch (Exception e) {
            log.error("Create category error name={}, type={}", c.getName(), c.getType(), e);
            throw new BusinessException("创建品类失败" , e);
        }
    }

    public int update(Category c, String operator) {
        /**
         * 更新品类
         * @param c 品类
         * @param operator 操作人
         * @return 影响行数
         */
        c.setUpdateBy(operator);
        c.setUpdateTime(LocalDateTime.now());
        try {
            return categoryMapper.update(c);
        } catch (Exception e) {
            log.error("Update category error id={}", c.getId(), e);
            throw new BusinessException("更新品类失败", e);
        }
    }

    public int delete(Long id) { return categoryMapper.deleteById(id); }

    public int batchUpdateOrder(List<Category> items) { return categoryMapper.batchUpdateOrder(items); }

    public int batchUpdateOrderById(List<Category> items) { return categoryMapper.batchUpdateOrderById(items); }
}
