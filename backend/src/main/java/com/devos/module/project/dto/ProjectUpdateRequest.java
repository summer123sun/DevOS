package com.devos.module.project.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ProjectUpdateRequest {

    @Size(max = 100, message = "项目名称不能超过 100 个字符")
    private String name;

    @Size(max = 2000, message = "项目说明不能超过 2000 个字符")
    private String description;

    @Size(max = 200, message = "技术栈不能超过 200 个字符")
    private String techStack;

    @Min(value = 0, message = "项目状态取值不合法")
    @Max(value = 3, message = "项目状态取值不合法")
    private Integer status;

    @Size(max = 255, message = "仓库地址不能超过 255 个字符")
    private String repoUrl;

    private LocalDate startDate;

    @NotNull(message = "缺少版本号")
    private Integer version;
}
