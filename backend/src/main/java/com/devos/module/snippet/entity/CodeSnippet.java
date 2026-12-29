package com.devos.module.snippet.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** M4 代码片段：对应 code_snippet。逻辑删除字段 deleted 由 MyBatis-Plus 全局配置处理。 */
@Data
@TableName("code_snippet")
public class CodeSnippet {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    /** 关联项目（可空） */
    private Long projectId;
    private String title;
    /** java / sql / js / ts / vue / shell / text */
    private String language;
    /** 代码正文，非空且 ≤200000 字符 */
    private String code;
    private String description;
    private Integer copyCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    /** 乐观锁版本号，手写 version 条件（基座未启用乐观锁插件） */
    private Integer version;
    private Integer deleted;
}
