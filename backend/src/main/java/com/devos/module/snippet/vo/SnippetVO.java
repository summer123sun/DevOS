package com.devos.module.snippet.vo;

import com.devos.module.knowledge.vo.NamedVO;
import com.devos.module.snippet.entity.CodeSnippet;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** API-22 列表项 / API-23、G-03 返回体（列表不带代码正文）。 */
@Data
public class SnippetVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String title;
    private String language;
    private String description;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private String projectName;
    private Integer copyCount;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<NamedVO> tags;

    public static SnippetVO from(CodeSnippet snippet) {
        SnippetVO vo = new SnippetVO();
        vo.id = snippet.getId();
        vo.title = snippet.getTitle();
        vo.language = snippet.getLanguage();
        vo.description = snippet.getDescription();
        vo.projectId = snippet.getProjectId();
        vo.copyCount = snippet.getCopyCount();
        vo.version = snippet.getVersion();
        vo.createdAt = snippet.getCreatedAt();
        vo.updatedAt = snippet.getUpdatedAt();
        return vo;
    }
}
