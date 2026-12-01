package com.aiplatform.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JwtUtil 安全测试：密钥校验与 token 类型区分。
 */
class JwtUtilTest {

    private static final String VALID_SECRET = "ai-drawing-platform-test-secret-key-32bytes-minimum";

    private JwtUtil newJwtUtil(String secret) throws Exception {
        return new JwtUtil(secret);
    }

    private void injectTtl(JwtUtil util, String fieldName, long value) throws Exception {
        Field f = JwtUtil.class.getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(util, value);
    }

    @Test
    void emptySecretShouldBeRejected() {
        assertThrows(IllegalStateException.class, () -> newJwtUtil(""));
        assertThrows(IllegalStateException.class, () -> newJwtUtil("   "));
    }

    @Test
    void shortSecretShouldBeRejected() {
        assertThrows(IllegalStateException.class, () -> newJwtUtil("short-key-123"));
    }

    @Test
    void validSecretShouldBeAccepted() throws Exception {
        JwtUtil util = newJwtUtil(VALID_SECRET);
        assertNotNull(util);
    }

    @Test
    void accessAndRefreshTokensShouldBeDistinguishable() throws Exception {
        JwtUtil util = newJwtUtil(VALID_SECRET);
        injectTtl(util, "accessTokenTtl", 900_000L);
        injectTtl(util, "refreshTokenTtl", 604_800_000L);

        String access = util.generateAccessToken("user-1", "alice");
        String refresh = util.generateRefreshToken("user-1", "alice");

        assertFalse(util.isRefreshToken(access), "access token 不应被当作 refresh token");
        assertTrue(util.isRefreshToken(refresh), "refresh token 应被正确识别");
        assertEquals("user-1", util.getUserIdFromToken(access));
    }

    @Test
    void tamperedTokenShouldBeRejected() throws Exception {
        JwtUtil util = newJwtUtil(VALID_SECRET);
        injectTtl(util, "accessTokenTtl", 900_000L);

        String token = util.generateAccessToken("user-1", "alice");
        String tampered = token.substring(0, token.length() - 3) + "abc";

        assertThrows(JwtException.class, () -> util.parseToken(tampered));
    }

    @Test
    void remainingTtlShouldBePositiveAndBounded() throws Exception {
        JwtUtil util = newJwtUtil(VALID_SECRET);
        injectTtl(util, "refreshTokenTtl", 604_800_000L);

        String refresh = util.generateRefreshToken("user-1", "alice");
        long remaining = util.getRemainingTtlMillis(refresh, 999L);

        assertTrue(remaining > 0 && remaining <= 604_800_000L,
                "剩余 TTL 应在 (0, 完整TTL] 区间内，实际: " + remaining);
    }
}
