package com.aiplatform.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Redis缓存服务
 * 实现Cache-Aside缓存模式，包含三大缓存问题防护：
 *
 * 1. 缓存穿透：对不存在的数据缓存空值（short TTL）
 * 2. 缓存击穿：使用Redisson分布式锁保证热点数据只有一个线程去查DB
 * 3. 缓存雪崩：为每个缓存Key的TTL添加随机偏移（±20%）
 */
@Service
public class CacheService {

    private static final Logger log = LoggerFactory.getLogger(CacheService.class);
    // 作品VO含 LocalDateTime 字段：注册 JavaTimeModule 才能序列化，
    // 并关闭时间戳数组输出，否则缓存中会存成 [year,month,...]，前端 new Date() 无法解析
    private static final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    /** 空值缓存TTL（防止缓存穿透） */
    private static final long NULL_VALUE_TTL_SECONDS = 60;

    /** 分布式锁等待超时 */
    private static final long LOCK_WAIT_SECONDS = 3;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private RedissonClient redissonClient;

    /**
     * Cache-Aside 读取模式
     *
     * 1. 先查Redis缓存
     * 2. 缓存命中 → 直接返回
     * 3. 缓存未命中 → 尝试获取分布式锁
     *    a. 获取锁成功 → 查DB → 写缓存 → 返回
     *    b. 获取锁失败 → 等待后重试读缓存
     *
     * @param key      缓存Key
     * @param ttlSeconds 缓存过期时间（秒），实际TTL会随机偏移±20%
     * @param type     返回值的Class类型
     * @param dbLoader 数据库加载函数（缓存未命中时回调）
     * @param <T>      返回值泛型
     * @return 缓存或数据库中的数据
     */
    public <T> T getWithCacheAside(String key, long ttlSeconds, Class<T> type, Supplier<T> dbLoader) {
        // 1. 先查Redis
        String cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            // 空值标记（防穿透）：返回null表示数据不存在
            if ("__NULL__".equals(cached)) {
                return null;
            }
            try {
                return objectMapper.readValue(cached, type);
            } catch (JsonProcessingException e) {
                log.warn("缓存反序列化失败: key={}", key, e);
                // 删除损坏的缓存
                redisTemplate.delete(key);
            }
        }

        // 2. 缓存未命中，获取分布式锁（防击穿）
        String lockKey = "lock:" + key;
        RLock lock = redissonClient.getLock(lockKey);
        try {
            if (lock.tryLock(LOCK_WAIT_SECONDS, TimeUnit.SECONDS)) {
                try {
                    // 双重检查：获取锁后再次检查缓存
                    cached = redisTemplate.opsForValue().get(key);
                    if (cached != null) {
                        if ("__NULL__".equals(cached)) return null;
                        return objectMapper.readValue(cached, type);
                    }

                    // 3. 查数据库
                    T data = dbLoader.get();

                    // 4. 写缓存（防雪崩：随机TTL偏移±20%）
                    if (data != null) {
                        long actualTtl = addRandomOffset(ttlSeconds);
                        String json = objectMapper.writeValueAsString(data);
                        redisTemplate.opsForValue().set(key, json, actualTtl, TimeUnit.SECONDS);
                    } else {
                        // 缓存空值（防穿透），短TTL
                        redisTemplate.opsForValue().set(key, "__NULL__", NULL_VALUE_TTL_SECONDS, TimeUnit.SECONDS);
                    }

                    return data;
                } finally {
                    lock.unlock();
                }
            } else {
                // 获取锁超时，等待后重试读缓存
                Thread.sleep(100);
                cached = redisTemplate.opsForValue().get(key);
                if (cached != null && !"__NULL__".equals(cached)) {
                    return objectMapper.readValue(cached, type);
                }
                return dbLoader.get();
            }
        } catch (InterruptedException | JsonProcessingException e) {
            Thread.currentThread().interrupt();
            log.error("缓存操作异常: key={}", key, e);
            return dbLoader.get();
        }
    }

    /**
     * 写入缓存
     */
    public void setCache(String key, Object value, long ttlSeconds) {
        try {
            String json = objectMapper.writeValueAsString(value);
            long actualTtl = addRandomOffset(ttlSeconds);
            redisTemplate.opsForValue().set(key, json, actualTtl, TimeUnit.SECONDS);
        } catch (JsonProcessingException e) {
            log.error("缓存写入失败: key={}", key, e);
        }
    }

    /**
     * 删除缓存（数据更新时调用，保证数据一致性）
     */
    public void deleteCache(String key) {
        redisTemplate.delete(key);
    }

    /**
     * 批量删除匹配模式的缓存Key
     */
    public void deleteByPattern(String pattern) {
        var keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    /**
     * 为TTL添加随机偏移（±20%），防止缓存雪崩
     */
    private long addRandomOffset(long ttlSeconds) {
        double offset = ttlSeconds * 0.2 * (Math.random() * 2 - 1); // -20% ~ +20%
        return Math.max(1, ttlSeconds + (long) offset);
    }
}
