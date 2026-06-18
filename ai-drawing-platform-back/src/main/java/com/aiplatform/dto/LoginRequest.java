package com.aiplatform.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求参数
 * 对应 POST /api/auth/login 请求体
 */
public class LoginRequest {

    /** 用户名 */
    @NotBlank(message = "账号不能为空")
    private String username;

    /** 密码（明文，与BCrypt哈希比对） */
    @NotBlank(message = "密码不能为空")
    private String password;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
