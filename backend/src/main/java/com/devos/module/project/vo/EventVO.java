package com.devos.module.project.vo;

import com.devos.module.project.entity.ProjectEvent;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class EventVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long projectId;
    private Integer eventType;
    private String title;
    private String content;
    private Integer refType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long refId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static EventVO from(ProjectEvent e) {
        EventVO vo = new EventVO();
        vo.id = e.getId();
        vo.projectId = e.getProjectId();
        vo.eventType = e.getEventType();
        vo.title = e.getTitle();
        vo.content = e.getContent();
        vo.refType = e.getRefType();
        vo.refId = e.getRefId();
        vo.createdAt = e.getCreatedAt();
        vo.updatedAt = e.getUpdatedAt();
        return vo;
    }
}
