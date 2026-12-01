package com.aiplatform.controller;

import com.aiplatform.annotation.NoAuth;
import com.aiplatform.annotation.RateLimit;
import com.aiplatform.common.Result;
import com.aiplatform.dto.LoginRequest;
import com.aiplatform.dto.PasswordChangeRequest;
import com.aiplatform.dto.RegisterRequest;
import com.aiplatform.dto.ResetPasswordRequest;
import com.aiplatform.dto.SendCodeRequest;
import com.aiplatform.security.AuthInterceptor;
import com.aiplatform.service.AuthService;
import com.aiplatform.service.EmailCodeService;
import com.aiplatform.service.SliderCaptchaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 认证接口控制器
 * 路由前缀: /api/auth
 * 与原Express routes/auth.js 路由完全对齐
 *
 * 端点对应关系:
 * - POST /api/auth/login      → login()
 * - POST /api/auth/register   → register()
 * - GET  /api/auth/userinfo   → getUserInfo()
 * - PUT  /api/auth/password   → changePassword()
 * - POST /api/auth/logout     → logout()           (新增)
 * - POST /api/auth/refresh    → refreshToken()     (新增)
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Autowired
    private EmailCodeService emailCodeService;

    @Autowired
    private SliderCaptchaService sliderCaptchaService;

    /**
     * 用户登录
     * 原Express: POST /api/auth/login
     * 响应格式: { code: 200, message: "登录成功", data: { token, user } }
     */
    @NoAuth
    @RateLimit(key = "login", limit = 10, window = 60, type = RateLimit.LimitType.IP, message = "登录频率过高，请稍后再试")
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        Map<String, Object> data = authService.login(request);
        return Result.ok("登录成功", data);
    }

    /**
     * 生成滑块拼图挑战
     */
    @NoAuth
    @GetMapping("/captcha/slider")
    public Result<Map<String, Object>> sliderCaptcha() {
        return Result.ok(sliderCaptchaService.generate());
    }

    /**
     * 发送邮箱验证码（须先通过滑块验证）
     */
    @NoAuth
    @RateLimit(key = "send-code", limit = 10, window = 60, type = RateLimit.LimitType.IP,
               message = "验证码发送过于频繁")
    @PostMapping("/send-code")
    public Result<Void> sendCode(@Valid @RequestBody SendCodeRequest request) {
        // 先校验滑块（内部一次性消费 token）
        sliderCaptchaService.verify(request.getCaptchaToken(), request.getTrail());
        emailCodeService.sendCode(request.getEmail());
        return Result.ok("验证码已发送");
    }

    /**
     * 用户注册
     * 原Express: POST /api/auth/register
     * 响应格式: { code: 200, message: "注册成功", data: { token, user } }
     */
    @NoAuth
    @RateLimit(key = "register", limit = 5, window = 60, type = RateLimit.LimitType.IP, message = "注册频率过高，请稍后再试")
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request) {
        Map<String, Object> data = authService.register(request);
        return Result.ok("注册成功", data);
    }

    /**
     * 忘记密码：凭邮箱验证码重置密码
     */
    @NoAuth
    @RateLimit(key = "reset-password", limit = 10, window = 60, type = RateLimit.LimitType.IP,
               message = "重置密码请求过于频繁")
    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return Result.ok("密码重置成功");
    }

    /**
     * 获取当前用户信息
     * 原Express: GET /api/auth/userinfo
     * 响应格式: { code: 200, data: { id, username, nickname, avatar, ... } }
     */
    @GetMapping("/userinfo")
    public Result<Map<String, Object>> getUserInfo() {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = authService.getUserInfo(userId);
        return Result.ok(data);
    }

    /**
     * 修改密码
     * 原Express: PUT /api/auth/password
     * 响应格式: { code: 200, message: "密码修改成功" }
     */
    @RateLimit(key = "change-password", limit = 3, window = 60, type = RateLimit.LimitType.USER)
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        String userId = AuthInterceptor.getCurrentUserId();
        authService.changePassword(userId, request);
        return Result.ok("密码修改成功");
    }

    /**
     * 用户登出
     * 将AccessToken与RefreshToken一并加入Redis黑名单，杜绝登出后继续续期
     * refreshToken 可为空，兼容旧客户端
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestBody(required = false) Map<String, String> body) {
        String accessToken = AuthInterceptor.getCurrentToken();
        String refreshToken = body == null ? null : body.get("refreshToken");
        authService.logout(accessToken, refreshToken);
        return Result.ok("已退出登录");
    }

    /**
     * 刷新Token（新增）
     * 使用RefreshToken换取新的AccessToken
     * 前端无需重新登录即可续期
     */
    @NoAuth
    @PostMapping("/refresh")
    public Result<Map<String, Object>> refreshToken(@RequestBody Map<String, String> body) {
        String refreshToken = body.get("refreshToken");
        Map<String, Object> data = authService.refreshToken(refreshToken);
        return Result.ok(data);
    }
}
