package com.devos.module.bug.vo;

import com.devos.module.bug.entity.BugRecord;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

/** API-25 列表项 / API-26、G-04 返回体（不含复现步骤与方案正文）。 */
@Data
public class BugVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String title;
    private String environment;
    private String errorMessage;
    private Integer status;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private String projectName;
    private LocalDateTime happenedAt;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer version;
    /** 是否已提交解决方案（供列表展示徽标） */
    private Boolean hasSolution;

    public static BugVO from(BugRecord record) {
        BugVO vo = new BugVO();
        vo.id = record.getId();
        vo.title = record.getTitle();
        vo.environment = record.getEnvironment();
        vo.errorMessage = record.getErrorMessage();
        vo.status = record.getStatus();
        vo.projectId = record.getProjectId();
        vo.happenedAt = record.getHappenedAt();
        vo.resolvedAt = record.getResolvedAt();
        vo.createdAt = record.getCreatedAt();
        vo.updatedAt = record.getUpdatedAt();
        vo.version = record.getVersion();
        return vo;
    }
}
