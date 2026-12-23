package com.devos.module.project.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TaskStatusRequest {

    @NotNull(message = "缺少目标状态")
    @Min(value = 0, message = "目标状态取值不合法")
    @Max(value = 3, message = "目标状态取值不合法")
    private Integer targetStatus;
}
