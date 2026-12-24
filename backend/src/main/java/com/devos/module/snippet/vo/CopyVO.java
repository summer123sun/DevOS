package com.devos.module.snippet.vo;

import lombok.Data;

/**
 * API-24 复制响应：按任务书 3.1 返回 {code, content, copyCount}。
 * code 与 content 均为代码正文（code 为兼容文档字面保留），前端建议使用 content。
 */
@Data
public class CopyVO {

    private String code;
    private String content;
    private Integer copyCount;

    public static CopyVO of(String code, Integer copyCount) {
        CopyVO vo = new CopyVO();
        vo.code = code;
        vo.content = code;
        vo.copyCount = copyCount;
        return vo;
    }
}
