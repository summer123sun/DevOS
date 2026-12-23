package com.devos.security;

import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 生成与解析（HS256）。密钥仅从环境变量 JWT_SECRET 读取。
 */
@Component
public class JwtUtil {

    private static final String ISSUER = "devos";

    private final SecretKey key;
    private final long expireSeconds;

    public JwtUtil(@Value("${devos.jwt.secret:}") String secret,
                   @Value("${devos.jwt.expire-hours:2}") long expireHours) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET 未配置：请设置环境变量 JWT_SECRET（至少 32 字节）");
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET 长度不足：至少 32 字节");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expireSeconds = expireHours * 3600L;
    }

    public String generate(LoginUser user) {
        Date now = new Date();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(user.userId()))
                .claim("username", user.username())
                .claim("role", user.role())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireSeconds * 1000L))
                .signWith(key)
                .compact();
    }

    public LoginUser parse(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            Long userId = Long.valueOf(claims.getSubject());
            String username = claims.get("username", String.class);
            Integer role = claims.get("role", Integer.class);
            return new LoginUser(userId, username, role);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "登录已过期，请重新登录");
        }
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }
}
