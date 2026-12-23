package com.devos.security;

/**
 * 当前登录态用户信息（来自 JWT 载荷，不含敏感字段）。
 */
public record LoginUser(Long userId, String username, Integer role) {

    public boolean isAdmin() {
        return role != null && role == 1;
    }
}
