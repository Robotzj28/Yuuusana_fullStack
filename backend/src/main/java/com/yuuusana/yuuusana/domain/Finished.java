package com.yuuusana.yuuusana.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class Finished {
    private Long id;
    @NotNull(message = "categoryId不能为空")
    private Long categoryId;
    @NotBlank(message = "名称不能为空")
    private String name;
    @NotNull(message = "售价不能为空")
    private BigDecimal price;
    private Integer orderIndex;
    private String createBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    private String updateBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    private Integer isDeleted;
    private String remark;

    private List<FinishedIngredient> ingredients;
}
