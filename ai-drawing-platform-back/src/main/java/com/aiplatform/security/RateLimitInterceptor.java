package com.aiplatform.security;

import com.aiplatform.annotation.RateLimit;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateIntervalUnit;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

/**
 * 分布式限流拦截器
 *
 * 双层限流策略：
 * 1. IP维度：所有接口默认每分钟60次（全局防护）
 * 2. 用户维度：@RateLimit注解自定义（如AI绘图每天50次）
 *
 * 使用Redisson RRateLimiter实现分布式限流，支持多实例部署
 */
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RateLimitInterceptor.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private RedissonClient redissonClient;

    /** IP维度默认限流：每分钟最大请求数 */
    @Value("${rate-limit.ip-max-per-minute:60}")
    private long ipMaxPerMinute;

    /** 用户维度默认限流：每日AI绘图最大次数 */
    @Value("${rate-limit.user-generate-per-day:50}")
    private long userGeneratePerDay;

    /**
     * 是否信任 X-Forwarded-For / X-Real-IP 请求头。
     * 默认关闭：这两个头可由客户端任意伪造，直接采信会导致 IP 限流被绕过。
     * 仅在应用部署于可信反向代理之后、且代理会覆盖这两个头时才开启。
     */
    @Value("${rate-limit.trust-proxy:false}")
    private boolean trustProxy;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                              Object handler) throws Exception {
        // 非Controller方法跳过
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        HandlerMethod handlerMethod = (HandlerMethod) handler;

        // ===== 第一层：IP维度全局限流 =====
        String clientIp = getClientIp(request);
        String ipRateKey = "rate:ip:" + clientIp + ":global";
        RRateLimiter ipLimiter = redissonClient.getRateLimiter(ipRateKey);
        // 设置限流规则：每分钟ipMaxPerMinute次
        ipLimiter.trySetRate(RateType.OVERALL, ipMaxPerMinute, 1, RateIntervalUnit.MINUTES);

        if (!ipLimiter.tryAcquire()) {
            log.warn("IP限流触发: {}", clientIp);
            response.setContentType("application/json;charset=UTF-8");
            response.setStatus(429);
            Map<String, Object> error = Map.of(
                "code", 429,
                "message", "请求过于频繁，请稍后再试"
            );
            response.getWriter().write(objectMapper.writeValueAsString(error));
            return false;
        }

        // ===== 第二层：自定义@RateLimit注解限流 =====
        RateLimit rateLimit = handlerMethod.getMethodAnnotation(RateLimit.class);
        if (rateLimit != null) {
            String rateKey;
            if (rateLimit.type() == RateLimit.LimitType.USER) {
                // 用户维度限流
                String userId = AuthInterceptor.getCurrentUserId();
                if (userId == null) {
                    // 未登录用户使用IP代替
                    userId = clientIp;
                }
                rateKey = "rate:user:" + userId + ":" + rateLimit.key();
            } else {
                // IP维度限流
                rateKey = "rate:ip:" + clientIp + ":" + rateLimit.key();
            }

            RRateLimiter limiter = redissonClient.getRateLimiter(rateKey);
            limiter.trySetRate(RateType.OVERALL, rateLimit.limit(),
                    rateLimit.window(),
                    RateIntervalUnit.valueOf(rateLimit.timeUnit().name()));

            if (!limiter.tryAcquire()) {
                log.warn("接口限流触发: key={}, ip={}", rateLimit.key(), clientIp);
                response.setContentType("application/json;charset=UTF-8");
                response.setStatus(429);
                Map<String, Object> error = Map.of(
                    "code", 429,
                    "message", rateLimit.message()
                );
                response.getWriter().write(objectMapper.writeValueAsString(error));
                return false;
            }
        }

        return true;
    }

    /**
     * 获取客户端IP。
     * 默认只取容器侧的 RemoteAddr（无法被请求头伪造）。
     * 只有显式开启 trust-proxy 后才采信代理注入的 X-Forwarded-For / X-Real-IP。
     */
    private String getClientIp(HttpServletRequest request) {
        if (trustProxy) {
            String ip = request.getHeader("X-Forwarded-For");
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // 代理链可能追加多个IP，第一个为原始客户端
                return ip.split(",")[0].trim();
            }
            ip = request.getHeader("X-Real-IP");
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                return ip.trim();
            }
        }
        return request.getRemoteAddr();
    }
}
