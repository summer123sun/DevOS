package com.devos.module.growth.vo;

import lombok.Data;

/**
 * API-39 管理员运行统计。
 */
@Data
public class AdminStatsVO {

    private Long userCount;
    private Long projectCount;
    private Long knowledgeCount;
    private Long snippetCount;
    private Long bugCount;
    private Long conversationCount;
    private Long memoryItemCount;
    private Long learningRecordCount;
}
