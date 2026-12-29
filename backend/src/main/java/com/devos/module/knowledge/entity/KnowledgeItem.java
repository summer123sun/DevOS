package com.devos.module.knowledge.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** M3 知识条目：对应 knowledge_item。逻辑删除字段 deleted 由 MyBatis-Plus 全局配置处理。 */
@Data
@TableName("knowledge_item")
public class KnowledgeItem {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    /** 所属分类，删除分类时置空 */
    private Long categoryId;
    /** 关联项目（可空） */
    private Long projectId;
    private String title;
    /** Markdown 正文 */
    private String content;
    /** 摘要，保存时自动截取正文前 300 字 */
    private String summary;
    /** 关键词，逗号分隔，供索引拼接 */
    private String keywords;
    /** 0 草稿 / 1 已发布 / 2 已归档 */
    private Integer status;
    /** 1 手工创建 / 2 AI 问答保存 / 3 Bug 转化 */
    private Integer sourceType;
    private Long sourceId;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    /** 乐观锁版本号，手写 version 条件（基座未启用乐观锁插件） */
    private Integer version;
    private Integer deleted;
}
