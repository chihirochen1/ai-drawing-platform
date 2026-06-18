package com.aiplatform.annotation;

import java.lang.annotation.*;

/**
 * 无需认证注解
 * 标记在Controller方法上，表示该接口不需要JWT Token验证即可访问
 * 与Express后端保持一致的公共接口：登录、注册、作品列表、作品详情
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface NoAuth {
}
