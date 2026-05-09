package com.yuuusana.yuuusana.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Category {
    private Long id;
    private Long parentId;

    @NotBlank(message = "品类名称不能为空")
    private String name;

    @NotBlank(message = "品类类型不能为空")
    private String type; // product/material/semi

    @NotNull(message = "顺序不能为空")
    private Integer orderIndex;

    private String createBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    private String updateBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    private Integer isDeleted;
    private String remark;
}
