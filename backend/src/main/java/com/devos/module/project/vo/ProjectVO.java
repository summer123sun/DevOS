package com.devos.module.project.vo;

import com.devos.module.project.entity.Project;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ProjectVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String name;
    private String description;
    private String techStack;
    private Integer status;
    private String repoUrl;
    private LocalDate startDate;
    private LocalDateTime archivedAt;
    private LocalDateTime lastActiveAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer version;
    private Long knowledgeCount;
    private Long snippetCount;
    private Long bugCount;
    private Long openTaskCount;

    public static ProjectVO from(Project p) {
        ProjectVO vo = new ProjectVO();
        vo.id = p.getId();
        vo.name = p.getName();
        vo.description = p.getDescription();
        vo.techStack = p.getTechStack();
        vo.status = p.getStatus();
        vo.repoUrl = p.getRepoUrl();
        vo.startDate = p.getStartDate();
        vo.archivedAt = p.getArchivedAt();
        vo.lastActiveAt = p.getLastActiveAt();
        vo.createdAt = p.getCreatedAt();
        vo.updatedAt = p.getUpdatedAt();
        vo.version = p.getVersion();
        return vo;
    }
}
