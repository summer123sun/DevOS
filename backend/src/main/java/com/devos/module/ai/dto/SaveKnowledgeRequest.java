package com.devos.module.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SaveKnowledgeRequest {

    @NotBlank(message = "请输入标题")
    @Size(max = 120, message = "标题不能超过 120 个字符")
    private String title;

    @NotBlank(message = "请输入正文")
    private String content;

    private Long categoryId;

    /** 来源消息 ID（可选），保存为 source_type=2 的知识草稿 */
    private Long sourceMessageId;
}
