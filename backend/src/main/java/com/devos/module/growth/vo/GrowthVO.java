package com.devos.module.growth.vo;

import lombok.Data;

import java.util.List;

/**
 * API-36 个人成长总览：目标、学习记录、近 6 个月月度投入统计、累计投入分钟数。
 */
@Data
public class GrowthVO {

    private List<GoalVO> goals;
    private List<RecordVO> records;
    private List<MonthlyStatVO> monthlyStats;
    private Integer totalMinutes;
}
