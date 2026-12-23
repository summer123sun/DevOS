package com.devos.module.memory.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SearchHitVO {

    /** project / knowledge / snippet / bug */
    private String sourceType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long sourceId;
    private String title;
    /** 已做 HTML 转义并用 mark 标签高亮关键词的摘要片段，前端可 v-html 渲染 */
    private String snippet;
    private String summary;
    /** title / keywords / content */
    private String hitField;
    private String route;
    private Double score;
    private LocalDateTime updatedAt;

    /** AI 上下文用纯文本片段（不输出到检索接口） */
    @JsonIgnore
    private String plainContent;
}
