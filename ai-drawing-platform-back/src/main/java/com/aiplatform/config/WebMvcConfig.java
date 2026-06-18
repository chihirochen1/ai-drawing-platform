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
 * 拦截器执行顺序（按注册顺序）：
 * 1. RateLimitInterceptor - 限流检查（最先执行，拒绝恶意请求）
 * 2. AuthInterceptor     - JWT认证检查
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;

    @Autowired
    private AuthInterceptor authInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 限流拦截器：拦截所有 /api/** 请求
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/**")
                .order(1);

        // 认证拦截器：拦截所有 /api/** 请求（@NoAuth接口自动跳过）
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .order(2);
    }
}
