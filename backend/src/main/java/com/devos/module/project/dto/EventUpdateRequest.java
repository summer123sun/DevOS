package com.devos.module.project.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EventUpdateRequest {

    @Size(max = 120, message = "日志标题不能超过 120 个字符")
    private String title;

    @Size(max = 5000, message = "日志内容不能超过 5000 个字符")
    private String content;
}
