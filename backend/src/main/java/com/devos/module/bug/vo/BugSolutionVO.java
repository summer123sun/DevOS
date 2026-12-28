package com.devos.module.bug.vo;

import com.devos.module.bug.entity.BugSolution;
import lombok.Data;

import java.time.LocalDateTime;

/** Bug 解决方案简明信息（API-41 的 solution 字段，无方案时为 null）。 */
@Data
public class BugSolutionVO {

    private String cause;
    private String solution;
    private String refUrl;
    private Integer verified;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static BugSolutionVO from(BugSolution entity) {
        BugSolutionVO vo = new BugSolutionVO();
        vo.cause = entity.getCause();
        vo.solution = entity.getSolution();
        vo.refUrl = entity.getRefUrl();
        vo.verified = entity.getVerified();
        vo.createdAt = entity.getCreatedAt();
        vo.updatedAt = entity.getUpdatedAt();
        return vo;
    }
}
