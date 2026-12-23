package com.devos.module.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ProjectCreateRequest {

    @NotBlank(message = "请输入项目名称")
    @Size(max = 100, message = "项目名称不能超过 100 个字符")
    private String name;

    @Size(max = 2000, message = "项目说明不能超过 2000 个字符")
    private String description;

    @Size(max = 200, message = "技术栈不能超过 200 个字符")
    private String techStack;

    @Size(max = 255, message = "仓库地址不能超过 255 个字符")
    private String repoUrl;

    private LocalDate startDate;
}
