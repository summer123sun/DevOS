package com.devos.module.knowledge.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** API-17 新建知识条目。 */
@Data
public class KnowledgeSaveRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 120, message = "标题不能超过 120 字")
    private String title;

    @NotBlank(message = "正文不能为空")
    private String content;

    private Long categoryId;
    private Long projectId;
    /** 0 草稿 / 1 已发布 / 2 已归档；不传默认 1，Bug 转化（sourceType=3）默认 0 */
    @Min(value = 0, message = "状态不合法")
    @Max(value = 2, message = "状态不合法")
    private Integer status;

    /** 1 手工创建 / 3 Bug 转化；2（AI 保存）走 API-34，不走本接口 */
    @Min(value = 1, message = "来源类型不合法")
    @Max(value = 3, message = "来源类型不合法")
    private Integer sourceType;

    /** sourceType=3 时必填，为本人 Bug 的 ID */
    private Long sourceId;

    private String keywords;

    /** 标签 ID 全量写入；标签须属于当前用户，不自动创建 */
    private List<Long> tagIds;
}
