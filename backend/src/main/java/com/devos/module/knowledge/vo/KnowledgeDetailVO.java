package com.devos.module.knowledge.vo;

import com.devos.module.knowledge.entity.KnowledgeItem;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** API-40 知识详情（docs/api.md 第 3 节 DTO）。 */
@Data
public class KnowledgeDetailVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String title;
    private String content;
    private String summary;
    private NamedVO category;
    private List<NamedVO> tags;
    /** project_id 字段与 memory_link 中 belong/related 的项目关联合并去重 */
    private List<NamedVO> projects;
    private Integer status;
    private Integer sourceType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long sourceId;
    private Integer viewCount;
    private String keywords;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static KnowledgeDetailVO from(KnowledgeItem item) {
        KnowledgeDetailVO vo = new KnowledgeDetailVO();
        vo.id = item.getId();
        vo.title = item.getTitle();
        vo.content = item.getContent();
        vo.summary = item.getSummary();
        vo.status = item.getStatus();
        vo.sourceType = item.getSourceType();
        vo.sourceId = item.getSourceId();
        vo.viewCount = item.getViewCount();
        vo.keywords = item.getKeywords();
        vo.version = item.getVersion();
        vo.createdAt = item.getCreatedAt();
        vo.updatedAt = item.getUpdatedAt();
        return vo;
    }
}
