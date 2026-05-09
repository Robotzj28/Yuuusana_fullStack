package com.yuuusana.yuuusana.domain;

import javax.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FinishedIngredient {
    private Long id;
    @NotNull(message = "finishedId不能为空")
    private Long finishedId;
    @NotNull(message = "refType不能为空")
    private String refType; // material/semi
    @NotNull(message = "refId不能为空")
    private Long refId;
    @NotNull(message = "weightGram不能为空")
    private java.math.BigDecimal weightGram;
    @NotNull(message = "lossRate不能为空")
    private Double lossRate; // 0-100
}
