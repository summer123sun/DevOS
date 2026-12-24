package com.devos.module.snippet.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** G-03 修改代码片段。 */
@Data
public class SnippetUpdateRequest {

    @NotNull(message = "缺少 version")
    private Integer version;

    @Size(max = 150, message = "标题不能超过 150 字")
    private String title;

    private String code;

    private String language;

    @Size(max = 500, message = "说明不能超过 500 字")
    private String description;

    /** 传 0 表示清空项目关联；不传表示不修改 */
    private Long projectId;

    /** 不传表示不改标签；传空数组表示清空标签 */
    private List<Long> tagIds;
}
