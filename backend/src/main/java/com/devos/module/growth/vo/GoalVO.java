package com.devos.module.growth.vo;

import com.devos.module.growth.entity.LearningGoal;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class GoalVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String title;
    private String description;
    private LocalDate targetDate;
    private Integer progress;
    private Integer status;
    private Integer recordCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static GoalVO from(LearningGoal g, int recordCount) {
        GoalVO vo = new GoalVO();
        vo.id = g.getId();
        vo.title = g.getTitle();
        vo.description = g.getDescription();
        vo.targetDate = g.getTargetDate();
        vo.progress = g.getProgress();
        vo.status = g.getStatus();
        vo.recordCount = recordCount;
        vo.createdAt = g.getCreatedAt();
        vo.updatedAt = g.getUpdatedAt();
        return vo;
    }
}
