package com.devos.module.project.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class TaskCreateRequest {

    @NotBlank(message = "请输入任务标题")
    @Size(max = 120, message = "任务标题不能超过 120 个字符")
    private String title;

    @Size(max = 5000, message = "任务描述不能超过 5000 个字符")
    private String description;

    @Min(value = 0, message = "优先级取值不合法")
    @Max(value = 3, message = "优先级取值不合法")
    private Integer priority;

    private LocalDate dueDate;

    private Integer sortNo;
}
