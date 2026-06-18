package com.aiplatform.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * SpringSecurity安全配置
 *
 * 职责：
 * 1. 提供BCryptPasswordEncoder Bean用于密码加密
 * 2. 禁用SpringSecurity默认的表单登录和HTTP Basic认证
 * 3. 放行所有API请求（鉴权由自定义AuthInterceptor处理）
 * 4. 禁用Session（使用JWT无状态认证）
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * BCrypt密码编码器
     * 用于用户注册时密码加密和登录时密码比对
     * BCrypt是单向哈希算法，不可逆，安全性远高于MD5/SHA
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 安全过滤链配置
     * 关闭SpringSecurity默认机制，使用自定义JWT拦截器进行鉴权
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // 禁用CSRF（前后端分离项目，使用JWT无需CSRF防护）
            .csrf(csrf -> csrf.disable())
            // 禁用Session（使用JWT无状态认证）
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // 放行所有请求（具体鉴权由AuthInterceptor负责）
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            // 禁用默认登录表单
            .formLogin(form -> form.disable())
            // 禁用HTTP Basic认证
            .httpBasic(basic -> basic.disable());

        return http.build();
    }
}
