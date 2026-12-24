package com.devos.module.knowledge.vo;

import com.devos.module.knowledge.entity.KnowledgeItem;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** API-16 列表项 / API-17、18 返回体。 */
@Data
public class KnowledgeVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String title;
    private String summary;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;
    private String categoryName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private String projectName;
    private Integer status;
    private Integer sourceType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long sourceId;
    private Integer viewCount;
    private String keywords;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    /** 列表附带标签简明信息 */
    private List<TagVO> tags;

    public static KnowledgeVO from(KnowledgeItem item) {
        KnowledgeVO vo = new KnowledgeVO();
        vo.id = item.getId();
        vo.title = item.getTitle();
        vo.summary = item.getSummary();
        vo.categoryId = item.getCategoryId();
        vo.projectId = item.getProjectId();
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
