package com.devos.module.account.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UpdateSettingRequest {

    @Pattern(regexp = "light|dark", message = "主题仅支持 light 或 dark")
    private String theme;

    @Pattern(regexp = "split|preview|edit", message = "编辑器模式仅支持 split、preview 或 edit")
    private String editorMode;

    private Integer pageSize;

    @Min(value = 0, message = "AI 开关取值仅支持 0 或 1")
    @Max(value = 1, message = "AI 开关取值仅支持 0 或 1")
    private Integer aiEnabled;
}
