package com.aiplatform.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Token黑名单服务
 * 基于Redis实现Token主动注销功能
 *
 * 用户登出时，将AccessToken加入黑名单，过期时间与Token剩余有效期一致
 * 每次接口请求时，AuthInterceptor检查Token是否在黑名单中
 */
@Service
public class TokenBlacklistService {

    private static final String BLACKLIST_PREFIX = "token:blacklist:";

    @Autowired
    private StringRedisTemplate redisTemplate;

    /**
     * 将Token加入黑名单
     *
     * @param token JWT Access Token
     * @param ttlMillis Token剩余有效时间（毫秒）
     */
    public void addToBlacklist(String token, long ttlMillis) {
        String key = BLACKLIST_PREFIX + token;
        redisTemplate.opsForValue().set(key, "1", ttlMillis, TimeUnit.MILLISECONDS);
    }

    /**
     * 检查Token是否在黑名单中
     *
     * @param token JWT Access Token
     * @return true表示已注销，false表示正常
     */
    public boolean isBlacklisted(String token) {
        String key = BLACKLIST_PREFIX + token;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
}
