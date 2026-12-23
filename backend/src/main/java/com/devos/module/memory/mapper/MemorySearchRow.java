package com.devos.module.memory.mapper;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 全文检索命中的索引行。
 */
@Data
public class MemorySearchRow {

    private Integer objType;
    private Long objId;
    private String title;
    private String summary;
    private String keywords;
    private String searchText;
    private Double score;
    private LocalDateTime updatedAt;
}
