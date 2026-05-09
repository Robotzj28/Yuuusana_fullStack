package com.yuuusana.yuuusana.mapper;

import com.yuuusana.yuuusana.domain.Material;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MaterialMapper {
    /** 查询原材料详情 */
    Material selectById(@Param("id") Long id);
    /** 分页查询原材料列表 */
    List<Material> selectList(@Param("categoryId") Long categoryId,
                              @Param("keyword") String keyword);
    /** 查询同品类最大排序索引 */
    Integer selectMaxOrderIndex(@Param("categoryId") Long categoryId);
    /** 根据唯一约束查询原材料 */
    Material selectByUnique(@Param("categoryId") Long categoryId,
                            @Param("name") String name,
                            @Param("brandModel") String brandModel);
    /** 新增原材料 */
    int insert(Material m);
    /** 更新原材料 */
    int update(Material m);
    /** 删除原材料（软删） */
    int deleteById(@Param("id") Long id);
    /** 批量更新排序索引 */
    int batchUpdateOrder(@Param("items") List<Material> items);
}
