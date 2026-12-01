package com.aiplatform.controller;

import com.aiplatform.common.Result;
import com.aiplatform.dto.SettingsSaveRequest;
import com.aiplatform.dto.TemplateRequest;
import com.aiplatform.security.AuthInterceptor;
import com.aiplatform.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * AI设置接口控制器
 * 路由前缀: /api/settings
 * 与原Express routes/settings.js 路由完全对齐
 *
 * 端点对应关系:
 * - GET    /api/settings             → getSettings()
 * - PUT    /api/settings             → saveSettings()
 * - POST   /api/settings/templates   → addTemplate()
 * - PUT    /api/settings/templates/:id → updateTemplate()
 * - DELETE /api/settings/templates/:id → deleteTemplate()
 */
@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    @Autowired
    private SettingsService settingsService;

    /**
     * 获取用户AI设置（apiKey脱敏返回）
     * 原Express: GET /api/settings
     * apiKey返回格式: 前6位 + "***" + 后4位
     */
    @GetMapping
    public Result<Map<String, Object>> getSettings() {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = settingsService.getSettings(userId);
        return Result.ok(data);
    }

    /**
     * 保存用户AI设置
     * 原Express: PUT /api/settings
     * 客户端传来脱敏apiKey(含***)时保留原密钥
     */
    @PutMapping
    public Result<Map<String, Object>> saveSettings(@RequestBody SettingsSaveRequest request) {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = settingsService.saveSettings(userId, request);
        return Result.ok("设置保存成功", data);
    }

    /**
     * 添加风格模板
     * 原Express: POST /api/settings/templates
     */
    @PostMapping("/templates")
    public Result<Map<String, Object>> addTemplate(@Valid @RequestBody TemplateRequest request) {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = settingsService.addTemplate(userId, request);
        return Result.ok("模板添加成功", data);
    }

    /**
     * 更新风格模板
     * 原Express: PUT /api/settings/templates/:id
     */
    @PutMapping("/templates/{id}")
    public Result<Map<String, Object>> updateTemplate(@PathVariable("id") String templateId,
                                                       @Valid @RequestBody TemplateRequest request) {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = settingsService.updateTemplate(userId, templateId, request);
        return Result.ok("模板更新成功", data);
    }

    /**
     * 删除风格模板
     * 原Express: DELETE /api/settings/templates/:id
     */
    @DeleteMapping("/templates/{id}")
    public Result<Void> deleteTemplate(@PathVariable("id") String templateId) {
        String userId = AuthInterceptor.getCurrentUserId();
        settingsService.deleteTemplate(userId, templateId);
        return Result.ok("模板删除成功");
    }
}
