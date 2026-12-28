package com.devos.module.bug.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** M5 Bug 解决方案：对应 bug_solution（与 Bug 1:1，uk_bug_solution_bug）。 */
@Data
@TableName("bug_solution")
public class BugSolution {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long bugId;
    private Long userId;
    private String cause;
    private String solution;
    private String refUrl;
    /** 0 未验证 / 1 已验证 */
    private Integer verified;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
