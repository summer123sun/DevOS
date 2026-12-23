package com.devos.module.growth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * learning_record 学习记录。
 */
@Data
@TableName("learning_record")
public class LearningRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private Long goalId;
    private String content;
    /** 字段名 durationMin 映射列 duration_min，API 字段名为 durationMinutes */
    private Integer durationMin;
    /** 字段名 recordDate 映射列 record_date，API 字段名为 studyDate */
    private LocalDate recordDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
