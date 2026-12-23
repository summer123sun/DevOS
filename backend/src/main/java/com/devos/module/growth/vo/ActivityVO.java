package com.devos.module.growth.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工作台最近动态（来源 memory_item）。
 */
@Data
public class ActivityVO {

    /** 1 项目，2 知识，3 代码片段，4 Bug，5 学习记录 */
    private Integer objType;
    private String objId;
    private String title;
    private String summary;
    private String route;
    private LocalDateTime updatedAt;
}
