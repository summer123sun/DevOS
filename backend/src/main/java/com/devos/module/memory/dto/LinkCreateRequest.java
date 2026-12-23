package com.devos.module.memory.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LinkCreateRequest {

    @NotNull(message = "缺少源对象类型")
    @Min(value = 1, message = "源对象类型不合法")
    @Max(value = 4, message = "源对象类型不合法")
    private Integer srcType;

    @NotNull(message = "缺少源对象 ID")
    private Long srcId;

    @NotNull(message = "缺少目标对象类型")
    @Min(value = 1, message = "目标对象类型不合法")
    @Max(value = 4, message = "目标对象类型不合法")
    private Integer dstType;

    @NotNull(message = "缺少目标对象 ID")
    private Long dstId;

    private String relation;
}
