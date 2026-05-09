package com.yuuusana.yuuusana.mapper;

import com.yuuusana.yuuusana.domain.SemiFinished;
import com.yuuusana.yuuusana.domain.SemiFinishedIngredient;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SemiFinishedMapper {
    /** 查询半成品详情 */
    SemiFinished selectById(@Param("id") Long id);
    /** 分页查询半成品列表 */
    List<SemiFinished> selectList(@Param("categoryId") Long categoryId,
                                  @Param("keyword") String keyword);
    /** 查询同品类最大排序索引 */
    Integer selectMaxOrderIndex(@Param("categoryId") Long categoryId);
    /** 新增半成品 */
    int insert(SemiFinished s);
    /** 更新半成品 */
    int update(SemiFinished s);
    /** 删除半成品（软删） */
    int deleteById(@Param("id") Long id);
    /** 批量更新排序索引 */
    int batchUpdateOrder(@Param("items") List<SemiFinished> items);

    // ingredients
    /** 删除半成品的所有配料 */
    int deleteIngredientsBySemiId(@Param("semiId") Long semiId);
    /** 批量插入配料 */
    int batchInsertIngredients(@Param("items") List<SemiFinishedIngredient> items);
    /** 查询半成品配料 */
    List<SemiFinishedIngredient> selectIngredients(@Param("semiId") Long semiId);
}
