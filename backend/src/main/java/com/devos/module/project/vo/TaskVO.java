package com.devos.module.project.vo;

import com.devos.module.project.entity.ProjectTask;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class TaskVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private String title;
    private String description;
    private Integer priority;
    private Integer status;
    private LocalDate dueDate;
    private LocalDateTime finishedAt;
    private Integer sortNo;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private boolean overdue;

    public static TaskVO from(ProjectTask task) {
        TaskVO vo = new TaskVO();
        vo.id = task.getId();
        vo.projectId = task.getProjectId();
        vo.title = task.getTitle();
        vo.description = task.getDescription();
        vo.priority = task.getPriority();
        vo.status = task.getStatus();
        vo.dueDate = task.getDueDate();
        vo.finishedAt = task.getFinishedAt();
        vo.sortNo = task.getSortNo();
        vo.version = task.getVersion();
        vo.createdAt = task.getCreatedAt();
        vo.updatedAt = task.getUpdatedAt();
        boolean unfinished = task.getStatus() != null && task.getStatus() != 2 && task.getStatus() != 3;
        vo.overdue = task.getDueDate() != null && unfinished && task.getDueDate().isBefore(LocalDate.now());
        return vo;
    }
}
