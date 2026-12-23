package com.devos.security;

import com.devos.common.BizException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Test
    void generateAndParseRoundTrip() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 2);
        LoginUser user = new LoginUser(1234567890123456789L, "summer", 0);

        String token = jwtUtil.generate(user);
        LoginUser parsed = jwtUtil.parse(token);

        assertEquals(user.userId(), parsed.userId());
        assertEquals("summer", parsed.username());
        assertEquals(0, parsed.role());
    }

    @Test
    void tamperedTokenRejected() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 2);
        String token = jwtUtil.generate(new LoginUser(1L, "alice", 0));
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");

        BizException ex = assertThrows(BizException.class, () -> jwtUtil.parse(tampered));
        assertEquals(40101, ex.getCode());
    }

    @Test
    void expiredTokenRejected() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, -1);
        String token = jwtUtil.generate(new LoginUser(1L, "alice", 0));

        assertThrows(BizException.class, () -> jwtUtil.parse(token));
    }

    @Test
    void shortOrBlankSecretRejected() {
        assertThrows(IllegalStateException.class, () -> new JwtUtil("short-secret", 2));
        assertThrows(IllegalStateException.class, () -> new JwtUtil("", 2));
    }
}
