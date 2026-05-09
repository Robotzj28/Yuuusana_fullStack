package com.yuuusana.yuuusana.mapper;

import com.yuuusana.yuuusana.domain.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CategoryMapper {
    /** 查询品类详情 */
    Category selectById(@Param("id") Long id);
    /** 分页查询品类列表 */
    List<Category> selectList(@Param("type") String type, @Param("keyword") String keyword);
    /** 新增品类 */
    int insert(Category c);
    /** 更新品类 */
    int update(Category c);
    /** 删除品类（软删） */
    int deleteById(@Param("id") Long id);
    /** 批量更新排序索引（传入id/orderIndex） */
    int batchUpdateOrder(@Param("items") List<Category> items);
    /** 批量更新排序索引（按id更新） */
    int batchUpdateOrderById(@Param("items") List<Category> items);
    /** 按名称与类型查询品类 */
    Category selectByNameAndType(@Param("name") String name, @Param("type") String type);
}
