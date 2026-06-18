package com.aiplatform.controller;

import com.aiplatform.common.Result;
import com.aiplatform.dto.ProfileUpdateRequest;
import com.aiplatform.security.AuthInterceptor;
import com.aiplatform.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户接口控制器
 * 路由前缀: /api/user
 * 与原Express routes/user.js 路由完全对齐
 *
 * 端点对应关系:
 * - PUT /api/user/profile → updateProfile()
 * - GET /api/user/stats   → getStats()
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * 更新用户个人资料（昵称/头像）
     * 原Express: PUT /api/user/profile
     * 响应格式: { code: 200, message: "更新成功", data: { id, username, nickname, avatar, ... } }
     */
    @PutMapping("/profile")
    public Result<Map<String, Object>> updateProfile(@RequestBody ProfileUpdateRequest request) {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = userService.updateProfile(userId, request);
        return Result.ok("更新成功", data);
    }

    /**
     * 获取用户统计数据
     * 原Express: GET /api/user/stats
     * 响应格式: { code: 200, data: { totalWorks, publishedWorks, draftWorks, totalLikes, totalViews } }
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = userService.getStats(userId);
        return Result.ok(data);
    }
}
