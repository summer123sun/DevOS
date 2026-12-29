package com.devos.module.bug.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/** API-27 提交原因与解决方案（1:1 upsert，提交后状态置 2 并写 resolved_at）。 */
@Data
public class BugSolutionRequest {

    private String cause;

    private String solution;

    @Size(max = 255, message = "参考链接不能超过 255 字符")
    private String refUrl;

    /** 是否已验证：0 否 / 1 是；不传默认 0 */
    private Integer verified;
}
