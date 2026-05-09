package com.yuuusana.yuuusana.mapper;

import com.yuuusana.yuuusana.domain.CostingRecord;
import com.yuuusana.yuuusana.domain.CostingPurchase;
import com.yuuusana.yuuusana.domain.CostingProduction;
import com.yuuusana.yuuusana.domain.CostingResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CostingRecordMapper {
    /** 查询核算记录列表 */
    List<CostingRecord> selectList();
    /** 查询核算记录详情 */
    CostingRecord selectById(@Param("id") Long id);
    /** 新增核算主记录（回填ID） */
    int insertRecord(CostingRecord r);
    /** 删除核算主记录 */
    int deleteRecord(@Param("id") Long id);

    /** 批量插入购入记录 */
    int batchInsertPurchases(@Param("items") List<CostingPurchase> items);
    /** 批量插入产量记录 */
    int batchInsertProductions(@Param("items") List<CostingProduction> items);
    /** 批量插入结果记录 */
    int batchInsertResults(@Param("items") List<CostingResult> items);

    /** 查询购入记录 */
    List<CostingPurchase> selectPurchases(@Param("recordId") Long recordId);
    /** 查询产量记录 */
    List<CostingProduction> selectProductions(@Param("recordId") Long recordId);
    /** 查询结果记录 */
    List<CostingResult> selectResults(@Param("recordId") Long recordId);
    /** 删除购入记录 */
    int deletePurchases(@Param("recordId") Long recordId);
    /** 删除产量记录 */
    int deleteProductions(@Param("recordId") Long recordId);
    /** 删除结果记录 */
    int deleteResults(@Param("recordId") Long recordId);
}
