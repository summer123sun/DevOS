package com.devos.module.growth.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * API-47 新增学习记录：goalId 可空，studyDate 为空时默认当天，durationMinutes 为空时默认 0。
 */
@Data
public class LearningRecordCreateRequest {

    private Long goalId;

    @NotBlank(message = "学习内容不能为空")
    @Size(max = 500, message = "学习内容不能超过 500 字")
    private String content;

    private LocalDate studyDate;

    @Min(value = 0, message = "学习时长不能为负数")
    private Integer durationMinutes;
}
