package com.devos.module.growth.vo;

import com.devos.module.growth.entity.LearningRecord;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class RecordVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long goalId;
    private String goalTitle;
    private String content;
    private LocalDate studyDate;
    private Integer durationMinutes;
    private LocalDateTime createdAt;

    public static RecordVO from(LearningRecord r, String goalTitle) {
        RecordVO vo = new RecordVO();
        vo.id = r.getId();
        vo.goalId = r.getGoalId();
        vo.goalTitle = goalTitle;
        vo.content = r.getContent();
        vo.studyDate = r.getRecordDate();
        vo.durationMinutes = r.getDurationMin();
        vo.createdAt = r.getCreatedAt();
        return vo;
    }
}
