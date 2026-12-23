package com.devos.module.growth.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

/**
 * 工作台常用代码片段（按 copy_count 倒序前 3 条）。
 */
@Data
public class SnippetBriefVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private String title;
    private String language;
    private String description;
    private Integer copyCount;
}
