package com.devos.module.snippet.vo;

import com.devos.module.knowledge.vo.NamedVO;
import com.devos.module.snippet.entity.CodeSnippet;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** API-42 代码片段详情（docs/api.md 第 3 节 DTO）。 */
@Data
public class SnippetDetailVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String title;
    private String language;
    private String code;
    private String description;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private String projectName;
    private List<NamedVO> tags;
    private Integer copyCount;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static SnippetDetailVO from(CodeSnippet snippet) {
        SnippetDetailVO vo = new SnippetDetailVO();
        vo.id = snippet.getId();
        vo.title = snippet.getTitle();
        vo.language = snippet.getLanguage();
        vo.code = snippet.getCode();
        vo.description = snippet.getDescription();
        vo.projectId = snippet.getProjectId();
        vo.copyCount = snippet.getCopyCount();
        vo.version = snippet.getVersion();
        vo.createdAt = snippet.getCreatedAt();
        vo.updatedAt = snippet.getUpdatedAt();
        return vo;
    }
}
