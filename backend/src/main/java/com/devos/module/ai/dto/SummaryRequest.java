package com.devos.module.ai.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class SummaryRequest {

    /** knowledge / event / bug */
    private String sourceType;

    @NotEmpty(message = "至少选择一条内容")
    private List<Long> sourceIds;

    /** summary（默认）/ troubleshoot / organize */
    private String mode;
}
