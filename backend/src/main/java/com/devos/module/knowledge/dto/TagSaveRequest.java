package com.devos.module.knowledge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** G-08 新建标签。 */
@Data
public class TagSaveRequest {

    @NotBlank(message = "标签名称不能为空")
    @Size(max = 30, message = "标签名称不能超过 30 字")
    private String name;

    /** #RRGGBB，不传使用默认主色 #2B5797 */
    @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "颜色需为 #RRGGBB 格式")
    private String color;
}
