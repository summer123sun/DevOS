package com.devos.security;

import com.devos.common.BizException;
import com.devos.common.ErrorCode;

/**
 * 当前请求的用户上下文（ThreadLocal），由 JwtAuthenticationFilter 写入并在请求结束时清理。
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long requireUserId() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return user.userId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
