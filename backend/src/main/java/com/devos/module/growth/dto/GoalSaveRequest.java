package com.devos.module.growth.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * API-37 新增或更新学习目标：id 为空新增，非空更新。
 */
@Data
public class GoalSaveRequest {

    private Long id;

    @NotBlank(message = "目标名称不能为空")
    @Size(max = 100, message = "目标名称不能超过 100 字")
    private String title;

    @Size(max = 500, message = "目标说明不能超过 500 字")
    private String description;

    private LocalDate targetDate;

    @Min(value = 0, message = "进度取值范围 0～100")
    @Max(value = 100, message = "进度取值范围 0～100")
    private Integer progress;

    /** 0 进行中，1 已完成，2 已放弃 */
    @Min(value = 0, message = "状态取值范围 0～2")
    @Max(value = 2, message = "状态取值范围 0～2")
    private Integer status;
}
