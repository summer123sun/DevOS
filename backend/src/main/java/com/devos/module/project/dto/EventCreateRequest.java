package com.devos.module.project.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EventCreateRequest {

    @NotBlank(message = "请输入日志标题")
    @Size(max = 120, message = "日志标题不能超过 120 个字符")
    private String title;

    @Size(max = 5000, message = "日志内容不能超过 5000 个字符")
    private String content;

    @Min(value = 0, message = "事件类型取值不合法")
    @Max(value = 0, message = "手工日志的事件类型只能为 0")
    private Integer eventType;
}
