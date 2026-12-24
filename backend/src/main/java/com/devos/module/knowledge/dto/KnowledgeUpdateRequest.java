package com.devos.module.knowledge.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** API-18 修改知识条目（含状态切换与乐观锁）。 */
@Data
public class KnowledgeUpdateRequest {

    @NotNull(message = "缺少 version")
    private Integer version;

    @Size(max = 120, message = "标题不能超过 120 字")
    private String title;

    private String content;

    /** 传 0 表示清空分类；不传表示不修改 */
    private Long categoryId;

    /** 传 0 表示清空项目关联；不传表示不修改 */
    private Long projectId;

    @Min(value = 0, message = "状态不合法")
    @Max(value = 2, message = "状态不合法")
    private Integer status;

    private String keywords;

    /** 不传表示不改标签；传空数组表示清空标签 */
    private List<Long> tagIds;
}
