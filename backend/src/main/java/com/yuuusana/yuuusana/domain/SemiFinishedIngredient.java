package com.yuuusana.yuuusana.domain;

import javax.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SemiFinishedIngredient {
    private Long id;
    @NotNull(message = "semiId不能为空")
    private Long semiId;
    @NotNull(message = "materialId不能为空")
    private Long materialId;
    @NotNull(message = "weightGram不能为空")
    private java.math.BigDecimal weightGram;
    @NotNull(message = "lossRate不能为空")
    private Double lossRate; // 0-100
}
