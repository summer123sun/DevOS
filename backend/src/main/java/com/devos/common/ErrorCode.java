package com.devos.common;

/**
 * 业务状态码（对应设计文档表 3-2）。
 */
public enum ErrorCode {

    SUCCESS(0, "成功"),
    BAD_REQUEST(40001, "参数校验失败"),
    UNAUTHORIZED(40101, "未登录或凭证已过期"),
    FORBIDDEN(40301, "资源不存在或无权访问"),
    NOT_FOUND(40401, "资源不存在"),
    CONFLICT(40901, "状态冲突"),
    TOO_MANY_REQUESTS(42901, "请求过于频繁"),
    INTERNAL_ERROR(50001, "服务内部错误"),
    SERVICE_UNAVAILABLE(50301, "外部依赖不可用");

    private final int code;
    private final String defaultMessage;

    ErrorCode(int code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public int getCode() {
        return code;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
