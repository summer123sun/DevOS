package com.devos.module.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ConversationRenameRequest {

    @NotBlank(message = "请输入会话标题")
    @Size(max = 100, message = "会话标题不能超过 100 个字符")
    private String title;
}
