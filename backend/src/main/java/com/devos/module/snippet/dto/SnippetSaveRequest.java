package com.devos.module.snippet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** API-23 保存代码片段。 */
@Data
public class SnippetSaveRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 150, message = "标题不能超过 150 字")
    private String title;

    /** 代码正文，非空且 ≤200000 字符（Service 层校验长度） */
    @NotBlank(message = "代码正文不能为空")
    private String code;

    /** java / sql / js / ts / vue / shell / text，不传默认 text */
    private String language;

    @Size(max = 500, message = "说明不能超过 500 字")
    private String description;

    /** 可选项目关联，须属于当前用户 */
    private Long projectId;

    /** 标签 ID 全量写入；标签须属于当前用户，不自动创建 */
    private List<Long> tagIds;
}
