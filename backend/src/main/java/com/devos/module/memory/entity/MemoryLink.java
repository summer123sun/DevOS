package com.devos.module.memory.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * memory_link：业务资源关联（knowledge_relation）沿用本表多态字段存储。
 * src_type / dst_type：1 项目，2 知识，3 代码，4 Bug。
 */
@Data
@TableName("memory_link")
public class MemoryLink {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private Integer srcType;
    private Long srcId;
    private Integer dstType;
    private Long dstId;
    private String relation;
    private LocalDateTime createdAt;
}
