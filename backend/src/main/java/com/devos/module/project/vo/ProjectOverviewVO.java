package com.devos.module.project.vo;

import lombok.Data;

import java.util.List;

@Data
public class ProjectOverviewVO {

    private ProjectVO project;
    private Long knowledgeCount;
    private Long snippetCount;
    private Long bugCount;
    private Long openTaskCount;
    private Long taskCount;
    private List<EventVO> recentEvents;
}
