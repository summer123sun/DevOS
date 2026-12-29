package com.devos.module.knowledge.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** API-21 关联项目/代码/Bug：源固定为当前知识条目（srcType=2）。 */
@Data
public class KnowledgeLinkRequest {

    /** 目标类型：1 项目 / 2 知识 / 3 代码 / 4 Bug */
    @NotNull(message = "缺少目标对象类型")
    @Min(value = 1, message = "目标对象类型不合法")
    @Max(value = 4, message = "目标对象类型不合法")
    private Integer dstType;

    @NotNull(message = "缺少目标对象 ID")
    private Long dstId;

    /** belong / related / solve / cite，默认 related */
    private String relation;
}
