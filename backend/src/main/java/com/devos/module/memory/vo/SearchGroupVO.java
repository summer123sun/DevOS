package com.devos.module.memory.vo;

import lombok.Data;

import java.util.List;

@Data
public class SearchGroupVO {

    private String type;
    private String typeName;
    private long total;
    private long page;
    private long size;
    private List<SearchHitVO> records;
}
