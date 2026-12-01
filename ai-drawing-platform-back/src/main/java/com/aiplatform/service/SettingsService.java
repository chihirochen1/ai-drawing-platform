package com.aiplatform.service;

import com.aiplatform.common.BusinessException;
import com.aiplatform.dto.SettingsSaveRequest;
import com.aiplatform.dto.TemplateRequest;
import com.aiplatform.entity.StyleTemplate;
import com.aiplatform.entity.UserSettings;
import com.aiplatform.mapper.StyleTemplateMapper;
import com.aiplatform.mapper.UserSettingsMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * AI设置服务
 * 处理用户AI参数配置、风格模板增删改查
 * 与原Express routes/settings.js 业务逻辑完全对齐
 */
@Service
public class SettingsService {

    @Autowired
    private UserSettingsMapper settingsMapper;

    @Autowired
    private StyleTemplateMapper templateMapper;

    @Autowired
    private CacheService cacheService;

    /**
     * 获取用户AI设置（apiKey脱敏返回）
     * 与原Express GET /api/settings 逻辑完全对齐
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getSettings(String userId) {
        // 缓存完整的脱敏结果（含风格模板），与 saveSettings 的失效 key 保持一致
        return cacheService.getWithCacheAside("settings:" + userId, 300, Map.class,
                () -> loadSettings(userId));
    }

    /**
     * 设置接口的查库逻辑（缓存未命中时由 CacheService 回调）
     */
    private Map<String, Object> loadSettings(String userId) {
        UserSettings settings = getOrCreateSettings(userId);

        Map<String, Object> result = settingsToMap(settings);

        // apiKey 无条件脱敏，短密钥也不能明文返回
        maskApiKey(result, settings.getApiKey());

        // 查询风格模板列表
        List<StyleTemplate> templates = templateMapper.selectList(
                new LambdaQueryWrapper<StyleTemplate>().eq(StyleTemplate::getUserId, userId));
        result.put("styleTemplates", templates);

        return result;
    }

    /**
     * 保存用户AI设置
     * 与原Express PUT /api/settings 逻辑完全对齐
     */
    @Transactional
    public Map<String, Object> saveSettings(String userId, SettingsSaveRequest request) {
        UserSettings settings = getOrCreateSettings(userId);

        // 智能合并：如果apiKey包含***，保留原密钥（与原Express逻辑一致）
        String newApiKey = request.getApiKey();
        if (newApiKey != null && newApiKey.contains("***") && settings.getApiKey() != null) {
            // 保留原密钥，不更新
        } else if (newApiKey != null) {
            settings.setApiKey(newApiKey);
        }

        if (request.getApiUrl() != null) settings.setApiUrl(request.getApiUrl());
        if (request.getDefaultWidth() != null) settings.setDefaultWidth(request.getDefaultWidth());
        if (request.getDefaultHeight() != null) settings.setDefaultHeight(request.getDefaultHeight());
        if (request.getDefaultSteps() != null) settings.setDefaultSteps(request.getDefaultSteps());
        if (request.getDefaultStrength() != null) settings.setDefaultStrength(request.getDefaultStrength());
        if (request.getDefaultModel() != null) settings.setDefaultModel(request.getDefaultModel());
        if (request.getImageFormat() != null) settings.setImageFormat(request.getImageFormat());
        if (request.getCacheEnabled() != null) settings.setCacheEnabled(request.getCacheEnabled());

        settings.setUpdatedAt(LocalDateTime.now());
        settingsMapper.updateById(settings);

        // 清除缓存
        cacheService.deleteCache("settings:" + userId);

        // 返回时脱敏处理
        Map<String, Object> result = settingsToMap(settings);
        maskApiKey(result, settings.getApiKey());

        List<StyleTemplate> templates = templateMapper.selectList(
                new LambdaQueryWrapper<StyleTemplate>().eq(StyleTemplate::getUserId, userId));
        result.put("styleTemplates", templates);

        return result;
    }

    /**
     * 添加风格模板
     * 与原Express POST /api/settings/templates 逻辑完全对齐
     */
    public Map<String, Object> addTemplate(String userId, TemplateRequest request) {
        if (request.getName() == null || request.getName().isEmpty() ||
            request.getPrompt() == null || request.getPrompt().isEmpty()) {
            throw BusinessException.badRequest("模板名称和提示词不能为空");
        }

        StyleTemplate template = new StyleTemplate();
        // 用 UUID 避免同一毫秒连续新增时主键冲突（主键为 id+user_id）
        template.setId(UUID.randomUUID().toString());
        template.setUserId(userId);
        template.setName(request.getName());
        template.setPrompt(request.getPrompt());
        template.setNegativePrompt(request.getNegativePrompt() != null ? request.getNegativePrompt() : "");
        template.setStyle(request.getStyle() != null ? request.getStyle() : "插画");

        templateMapper.insert(template);

        // 模板列表包含在 settings 缓存里，必须一并失效
        cacheService.deleteCache("settings:" + userId);

        return templateToMap(template);
    }

    /**
     * 更新风格模板
     * 与原Express PUT /api/settings/templates/:id 逻辑完全对齐
     */
    public Map<String, Object> updateTemplate(String userId, String templateId, TemplateRequest request) {
        // 查询模板（复合主键：id + userId）
        StyleTemplate template = templateMapper.selectOne(
                new LambdaQueryWrapper<StyleTemplate>()
                        .eq(StyleTemplate::getId, templateId)
                        .eq(StyleTemplate::getUserId, userId));

        if (template == null) {
            throw BusinessException.notFound("模板不存在");
        }

        // 合并更新（保留id不变，与原Express逻辑一致）
        if (request.getName() != null) template.setName(request.getName());
        if (request.getPrompt() != null) template.setPrompt(request.getPrompt());
        if (request.getNegativePrompt() != null) template.setNegativePrompt(request.getNegativePrompt());
        if (request.getStyle() != null) template.setStyle(request.getStyle());

        templateMapper.update(template,
                new LambdaQueryWrapper<StyleTemplate>()
                        .eq(StyleTemplate::getId, templateId)
                        .eq(StyleTemplate::getUserId, userId));

        cacheService.deleteCache("settings:" + userId);

        return templateToMap(template);
    }

    /**
     * 删除风格模板
     * 与原Express DELETE /api/settings/templates/:id 逻辑完全对齐
     */
    public void deleteTemplate(String userId, String templateId) {
        templateMapper.delete(new LambdaQueryWrapper<StyleTemplate>()
                .eq(StyleTemplate::getId, templateId)
                .eq(StyleTemplate::getUserId, userId));

        cacheService.deleteCache("settings:" + userId);
    }

    /**
     * 获取或创建用户设置（内部方法）
     */
    private UserSettings getOrCreateSettings(String userId) {
        UserSettings settings = settingsMapper.selectOne(
                new LambdaQueryWrapper<UserSettings>().eq(UserSettings::getUserId, userId));

        if (settings == null) {
            settings = new UserSettings();
            settings.setUserId(userId);
            settings.setApiUrl("https://qweapi.com/v1");
            settings.setApiKey("");
            settings.setDefaultWidth(512);
            settings.setDefaultHeight(512);
            settings.setDefaultSteps(12);
            settings.setDefaultStrength(new BigDecimal("0.50"));
            settings.setDefaultModel("gpt-image-2");
            settings.setImageFormat("png");
            settings.setCacheEnabled(true);
            settings.setUpdatedAt(LocalDateTime.now());
            try {
                settingsMapper.insert(settings);
            } catch (DuplicateKeyException e) {
                // 并发首次访问：另一个请求已插入，重查即可
                settings = settingsMapper.selectOne(
                        new LambdaQueryWrapper<UserSettings>().eq(UserSettings::getUserId, userId));
            }
        }

        return settings;
    }

    /**
     * apiKey 脱敏：长密钥保留前6后4，短密钥全部打码。
     * 保持 "*********" 格式以兼容 saveSettings 里"含 *** 则保留原密钥"的逻辑。
     */
    private void maskApiKey(Map<String, Object> result, String apiKey) {
        if (apiKey == null || apiKey.isEmpty()) {
            result.put("apiKey", "");
        } else if (apiKey.length() > 10) {
            result.put("apiKey", apiKey.substring(0, 6) + "***" + apiKey.substring(apiKey.length() - 4));
        } else {
            result.put("apiKey", "******");
        }
    }

    private Map<String, Object> settingsToMap(UserSettings s) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("apiUrl", s.getApiUrl());
        map.put("apiKey", s.getApiKey());
        map.put("defaultWidth", s.getDefaultWidth());
        map.put("defaultHeight", s.getDefaultHeight());
        map.put("defaultSteps", s.getDefaultSteps());
        map.put("defaultStrength", s.getDefaultStrength());
        map.put("defaultModel", s.getDefaultModel());
        map.put("imageFormat", s.getImageFormat());
        map.put("cacheEnabled", s.getCacheEnabled());
        return map;
    }

    private Map<String, Object> templateToMap(StyleTemplate t) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", t.getId());
        map.put("name", t.getName());
        map.put("prompt", t.getPrompt());
        map.put("negativePrompt", t.getNegativePrompt());
        map.put("style", t.getStyle());
        return map;
    }
}
