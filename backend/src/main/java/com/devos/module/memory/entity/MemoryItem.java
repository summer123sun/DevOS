package com.devos.module.memory.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * memory_item 统一检索索引（冗余、可重建，不设外键）。
 */
@Data
@TableName("memory_item")
public class MemoryItem {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private Integer objType;
    private Long objId;
    private String title;
    private String summary;
    private String keywords;
    private String searchText;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
