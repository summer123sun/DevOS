package com.devos.module.bug.vo;

import com.devos.module.bug.entity.BugRecord;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

/** API-41 Bug 详情（现象、环境、错误信息、复现步骤、状态及解决方案；无方案时 solution=null）。 */
@Data
public class BugDetailVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String title;
    private String environment;
    private String errorMessage;
    private String reproduceStep;
    private Integer status;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private String projectName;
    private LocalDateTime happenedAt;
    private LocalDateTime resolvedAt;
    private BugSolutionVO solution;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static BugDetailVO from(BugRecord record) {
        BugDetailVO vo = new BugDetailVO();
        vo.id = record.getId();
        vo.title = record.getTitle();
        vo.environment = record.getEnvironment();
        vo.errorMessage = record.getErrorMessage();
        vo.reproduceStep = record.getReproduceStep();
        vo.status = record.getStatus();
        vo.projectId = record.getProjectId();
        vo.happenedAt = record.getHappenedAt();
        vo.resolvedAt = record.getResolvedAt();
        vo.version = record.getVersion();
        vo.createdAt = record.getCreatedAt();
        vo.updatedAt = record.getUpdatedAt();
        return vo;
    }
}
