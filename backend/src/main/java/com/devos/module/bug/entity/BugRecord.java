package com.devos.module.bug.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** M5 Bug 记录：对应 bug_record。逻辑删除字段 deleted 由 MyBatis-Plus 全局配置处理。 */
@Data
@TableName("bug_record")
public class BugRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    /** 发生项目（可空） */
    private Long projectId;
    /** 问题标题，一句话描述现象 */
    private String title;
    /** 发生环境：系统、版本、依赖 */
    private String environment;
    /** 错误信息或堆栈 */
    private String errorMessage;
    /** 复现步骤 */
    private String reproduceStep;
    /** 0 待处理 / 1 排查中 / 2 已解决 / 3 已关闭 */
    private Integer status;
    private LocalDateTime happenedAt;
    /** status=2 时写入 */
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer version;
    private Integer deleted;
}
