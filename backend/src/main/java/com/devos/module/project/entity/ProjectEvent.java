package com.devos.module.project.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("project_event")
public class ProjectEvent {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long projectId;
    private Long userId;
    private Integer eventType;
    private String title;
    private String content;
    private Integer refType;
    private Long refId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
