package com.devos.module.ai.vo;

import lombok.Data;

import java.util.List;

@Data
public class SummaryVO {

    private String content;
    private String model;
    private int sourceCount;
    private List<ReferenceVO> references;
}
