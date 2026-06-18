package com.aiplatform.annotation;

import java.lang.annotation.*;
import java.util.concurrent.TimeUnit;

/**
 * 接口限流注解
 * 可标注在Controller类或方法上，支持IP维度和用户维度两种限流策略
 *
 * 使用示例：
 * @RateLimit(key = "generate", limit = 50, window = 86400, type = LimitType.USER)
 * 表示每个用户每天最多调用50次该接口
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    /** 限流标识key（不同接口使用不同key） */
    String key() default "";

    /** 在时间窗口内允许的最大请求次数 */
    long limit() default 60;

    /** 时间窗口大小 */
    long window() default 60;

    /** 时间单位，默认秒 */
    TimeUnit timeUnit() default TimeUnit.SECONDS;

    /** 限流维度 */
    LimitType type() default LimitType.IP;

    /** 限流触发时的提示信息 */
    String message() default "请求过于频繁，请稍后再试";

    /**
     * 限流维度枚举
     */
    enum LimitType {
        /** 基于客户端IP限流 */
        IP,
        /** 基于登录用户限流 */
        USER
    }
}
