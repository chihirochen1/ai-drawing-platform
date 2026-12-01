package com.aiplatform.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT令牌工具类
 * 负责AccessToken和RefreshToken的生成、解析、校验
 *
 * Access Token: 短期有效（15分钟），用于接口鉴权
 * Refresh Token: 长期有效（7天），仅用于刷新Access Token
 *
 * 与原Express后端base64(userId:timestamp)格式完全不同，
 * 使用标准JJWT库生成带签名、过期时间的JWT令牌
 */
@Component
public class JwtUtil {

    private final SecretKey secretKey;

    /** Access Token过期时间（毫秒），默认15分钟 */
    @Value("${jwt.access-token-ttl:900000}")
    private long accessTokenTtl;

    /** Refresh Token过期时间（毫秒），默认7天 */
    @Value("${jwt.refresh-token-ttl:604800000}")
    private long refreshTokenTtl;

    /** Token签发者 */
    @Value("${jwt.issuer:ai-drawing-platform}")
    private String issuer;

    public JwtUtil(@Value("${jwt.secret}") String secret) {
        // 拒绝空密钥或短密钥：HMAC-SHA256 需要至少 256 位（32 字节）密钥。
        // 绝不能把空串/短串补 0 凑长度——那会产生所有实例共用的可预测密钥，
        // 攻击者可自行签发任意用户的 token，等于完全绕过认证。
        if (secret == null || secret.trim().isEmpty()) {
            throw new IllegalStateException(
                    "JWT 密钥不能为空：请通过环境变量 JWT_SECRET 配置至少 32 字符的安全密钥");
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "JWT 密钥长度不足：当前 " + keyBytes.length + " 字节，至少需要 32 字节");
        }
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 生成Access Token（短期，用于接口鉴权）
     *
     * @param userId   用户ID
     * @param username 用户名
     * @return JWT Access Token字符串
     */
    public String generateAccessToken(String userId, String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("type", "access");

        Date now = new Date();
        return Jwts.builder()
                .claims(claims)
                .issuer(issuer)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + accessTokenTtl))
                .signWith(secretKey)
                .compact();
    }

    /**
     * 生成Refresh Token（长期，仅用于刷新Access Token）
     *
     * @param userId   用户ID
     * @param username 用户名
     * @return JWT Refresh Token字符串
     */
    public String generateRefreshToken(String userId, String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("type", "refresh");

        Date now = new Date();
        return Jwts.builder()
                .claims(claims)
                .issuer(issuer)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + refreshTokenTtl))
                .signWith(secretKey)
                .compact();
    }

    /**
     * 解析并验证JWT令牌
     *
     * @param token JWT令牌字符串
     * @return 解析后的Claims对象
     * @throws JwtException 令牌无效、过期、签名错误等
     */
    public Claims parseToken(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(secretKey)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从Token中提取用户ID
     *
     * @param token JWT令牌字符串
     * @return 用户ID，解析失败返回null
     */
    public String getUserIdFromToken(String token) {
        try {
            return parseToken(token).get("userId", String.class);
        } catch (JwtException e) {
            return null;
        }
    }

    /**
     * 判断Token是否为RefreshToken类型
     */
    public boolean isRefreshToken(String token) {
        try {
            String type = parseToken(token).get("type", String.class);
            return "refresh".equals(type);
        } catch (JwtException e) {
            return false;
        }
    }

    /**
     * 从请求头中提取Bearer Token
     *
     * @param authHeader Authorization请求头的值
     * @return Token字符串（不含Bearer前缀），格式不正确返回null
     */
    public static String extractToken(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }

    /**
     * 计算 token 的剩余有效期（毫秒），用于黑名单 TTL。
     * 解析失败时返回 fallback，避免登出流程中断。
     */
    public long getRemainingTtlMillis(String token, long fallbackMillis) {
        try {
            Date expiration = parseToken(token).getExpiration();
            long remaining = expiration.getTime() - System.currentTimeMillis();
            return remaining > 0 ? remaining : 1;
        } catch (Exception e) {
            return fallbackMillis;
        }
    }

    public long getAccessTokenTtl() { return accessTokenTtl; }
    public long getRefreshTokenTtl() { return refreshTokenTtl; }
}
