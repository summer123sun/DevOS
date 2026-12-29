package com.devos.module.bug.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/** G-04 修改 Bug（含单向状态流转与乐观锁）。 */
@Data
public class BugUpdateRequest {

    @NotNull(message = "缺少 version")
    private Integer version;

    @Size(max = 200, message = "标题不能超过 200 字")
    private String title;

    @Size(max = 200, message = "环境不能超过 200 字")
    private String environment;

    private String errorMessage;

    private String reproduceStep;

    @Min(value = 0, message = "状态不合法")
    @Max(value = 3, message = "状态不合法")
    private Integer status;

    /** 传 0 表示清空项目关联；不传表示不修改 */
    private Long projectId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime happenedAt;
}
