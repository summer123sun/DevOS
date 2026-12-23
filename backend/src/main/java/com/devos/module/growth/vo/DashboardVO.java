package com.devos.module.growth.vo;

import lombok.Data;

import java.util.List;

/**
 * API-35 工作台概览（一次聚合）。
 */
@Data
public class DashboardVO {

    private Stats stats;
    private List<ActivityVO> recentActivities;
    private List<GoalVO> goals;
    private List<TaskBriefVO> todoTasks;
    private List<SnippetBriefVO> topSnippets;

    @Data
    public static class Stats {
        /** 未归档项目数（status 不为 3 且未删除） */
        private Long activeProjectCount;
        /** 待办 + 进行中任务数 */
        private Long todoTaskCount;
        /** 未删除知识条目数（含草稿与已发布） */
        private Long knowledgeCount;
        /** 已解决 Bug 数（status=2） */
        private Long resolvedBugCount;
    }
}
