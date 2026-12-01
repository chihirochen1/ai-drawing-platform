package com.aiplatform.config;

import com.aiplatform.security.AuthInterceptor;
import com.aiplatform.security.RateLimitInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC配置
 * 注册自定义拦截器并配置拦截路径
 *
 * 拦截器执行顺序（按 order 值）：
 * 1. AuthInterceptor     - JWT认证检查（先执行，把 userId 写入 ThreadLocal）
 * 2. RateLimitInterceptor - 限流检查（USER 维度限流依赖上面写入的 userId）
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;

    @Autowired
    private AuthInterceptor authInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 认证拦截器必须先执行：USER 维度限流要从它写入的 ThreadLocal 取 userId
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .order(1);

        // 限流拦截器：拦截所有 /api/** 请求，放在认证之后
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/**")
                .order(2);
    }
}
