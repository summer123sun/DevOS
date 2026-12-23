package com.devos.module.growth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * learning_goal 学习目标。
 */
@Data
@TableName("learning_goal")
public class LearningGoal {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private String title;
    private String description;
    private LocalDate targetDate;
    private Integer progress;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
