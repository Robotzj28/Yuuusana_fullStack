package com.yuuusana.yuuusana.mapper;

import com.yuuusana.yuuusana.domain.Finished;
import com.yuuusana.yuuusana.domain.FinishedIngredient;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FinishedMapper {
    /** 查询成品详情 */
    Finished selectById(@Param("id") Long id);
    /** 分页查询成品列表 */
    List<Finished> selectList(@Param("categoryId") Long categoryId,
                              @Param("keyword") String keyword);
    /** 查询同品类最大排序索引 */
    Integer selectMaxOrderIndex(@Param("categoryId") Long categoryId);
    /** 新增成品 */
    int insert(Finished f);
    /** 更新成品 */
    int update(Finished f);
    /** 删除成品（软删） */
    int deleteById(@Param("id") Long id);
    /** 批量更新排序索引 */
    int batchUpdateOrder(@Param("items") List<Finished> items);

    // ingredients
    /** 删除成品的所有配料 */
    int deleteIngredientsByFinishedId(@Param("finishedId") Long finishedId);
    /** 批量插入配料 */
    int batchInsertIngredients(@Param("items") List<FinishedIngredient> items);
    /** 查询成品配料 */
    List<FinishedIngredient> selectIngredients(@Param("finishedId") Long finishedId);
}
