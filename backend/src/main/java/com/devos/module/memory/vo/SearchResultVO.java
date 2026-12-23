package com.devos.module.memory.vo;

import lombok.Data;

import java.util.List;

@Data
public class SearchResultVO {

    private long total;
    private long took;
    private String query;
    private List<SearchGroupVO> groups;
}
