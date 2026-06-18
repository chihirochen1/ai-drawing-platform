package com.aiplatform.migration;

import com.aiplatform.entity.*;
import com.aiplatform.mapper.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * JSON数据 → MySQL批量迁移工具
 *
 * 使用方式：
 * 1. 确保旧的 server/data/ 目录可访问（设置 json.data.path 指向）
 * 2. 启动SpringBoot应用，添加启动参数: --migrate=true
 * 3. 迁移完成后，该标记不会再次执行（可通过环境变量控制）
 *
 * 迁移内容：
 * - users.json      → t_user（密码BCrypt加密）
 * - works.json      → t_work + t_work_like
 * - settings.json   → t_user_settings + t_style_template
 */
@Component
public class JsonToMySqlMigration implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(JsonToMySqlMigration.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    /** JSON数据文件目录（默认指向原Express项目的data目录） */
    private static final String JSON_DATA_PATH = System.getProperty("json.data.path",
            "../server/data");

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private WorkMapper workMapper;

    @Autowired
    private WorkLikeMapper workLikeMapper;

    @Autowired
    private UserSettingsMapper settingsMapper;

    @Autowired
    private StyleTemplateMapper templateMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // 仅当传入 --migrate=true 参数时才执行迁移
        boolean shouldMigrate = Arrays.asList(args).contains("--migrate=true");
        if (!shouldMigrate) {
            log.info("迁移未触发。如需迁移数据，请添加启动参数: --migrate=true");
            return;
        }

        log.info("========================================");
        log.info("  开始数据迁移: JSON → MySQL");
        log.info("  数据源目录: {}", JSON_DATA_PATH);
        log.info("========================================");

        try {
            migrateUsers();
            migrateWorks();
            migrateSettings();
            log.info("========================================");
            log.info("  数据迁移完成！");
            log.info("========================================");
        } catch (Exception e) {
            log.error("数据迁移失败", e);
        }
    }

    /**
     * 迁移用户数据: users.json → t_user
     * 关键操作：将明文密码转为BCrypt哈希
     */
    private void migrateUsers() throws Exception {
        File file = new File(JSON_DATA_PATH, "users.json");
        if (!file.exists()) {
            log.warn("users.json 不存在，跳过用户迁移");
            return;
        }

        List<Map<String, Object>> users = objectMapper.readValue(file,
                new TypeReference<List<Map<String, Object>>>() {});

        int count = 0;
        for (Map<String, Object> u : users) {
            String userId = (String) u.get("id");

            // 检查是否已存在（避免重复导入）
            if (userMapper.selectById(userId) != null) {
                log.info("用户 {} 已存在，跳过", userId);
                continue;
            }

            User user = new User();
            user.setId(userId);
            user.setUsername((String) u.get("username"));

            // 关键：明文密码 → BCrypt加密
            String plainPassword = (String) u.get("password");
            user.setPassword(passwordEncoder.encode(plainPassword));

            user.setNickname((String) u.get("nickname"));
            user.setAvatar((String) u.getOrDefault("avatar", ""));
            user.setCreatedAt(parseDateTime((String) u.get("createdAt")));
            user.setUpdatedAt(LocalDateTime.now());

            userMapper.insert(user);
            count++;
            log.info("迁移用户: {} ({})", user.getUsername(), userId);
        }
        log.info("用户迁移完成: {} 条记录（密码已BCrypt加密）", count);
    }

    /**
     * 迁移作品数据: works.json → t_work + t_work_like
     */
    private void migrateWorks() throws Exception {
        File file = new File(JSON_DATA_PATH, "works.json");
        if (!file.exists()) {
            log.warn("works.json 不存在，跳过作品迁移");
            return;
        }

        List<Map<String, Object>> works = objectMapper.readValue(file,
                new TypeReference<List<Map<String, Object>>>() {});

        int workCount = 0;
        int likeCount = 0;

        for (Map<String, Object> w : works) {
            String workId = (String) w.get("id");

            if (workMapper.selectById(workId) != null) {
                log.info("作品 {} 已存在，跳过", workId);
                continue;
            }

            Work work = new Work();
            work.setId(workId);
            work.setUserId((String) w.get("userId"));
            work.setTitle((String) w.getOrDefault("title", "未命名作品"));
            work.setImageUrl((String) w.getOrDefault("imageUrl", ""));
            work.setPrompt((String) w.getOrDefault("prompt", ""));
            work.setNegativePrompt((String) w.getOrDefault("negativePrompt", ""));
            work.setStyle((String) w.getOrDefault("style", "插画"));
            work.setWidth(toInt(w.get("width"), 512));
            work.setHeight(toInt(w.get("height"), 512));
            work.setSteps(toInt(w.get("steps"), 12));
            work.setStrength(toBigDecimal(w.get("strength"), new BigDecimal("0.50")));
            work.setModel((String) w.getOrDefault("model", "gpt-image-2"));
            work.setStatus((String) w.getOrDefault("status", "draft"));
            work.setLikes(toInt(w.get("likes"), 0));
            work.setViews(toInt(w.get("views"), 0));
            work.setCreatedAt(parseDateTime((String) w.get("createdAt")));
            work.setUpdatedAt(parseDateTime((String) w.getOrDefault("updatedAt",
                    w.get("createdAt") != null ? w.get("createdAt").toString() : null)));

            workMapper.insert(work);
            workCount++;

            // 迁移点赞关联数据
            @SuppressWarnings("unchecked")
            List<String> likedBy = (List<String>) w.getOrDefault("likedBy", Collections.emptyList());
            for (String likedUserId : likedBy) {
                // 检查是否已存在
                WorkLike checkLike = new WorkLike();
                checkLike.setWorkId(workId);
                checkLike.setUserId(likedUserId);
                if (workLikeMapper.selectOne(checkLike) != null) {
                    continue; // 已存在
                }
                WorkLike like = new WorkLike();
                like.setWorkId(workId);
                like.setUserId(likedUserId);
                like.setCreatedAt(LocalDateTime.now());
                workLikeMapper.insert(like);
                likeCount++;
            }
        }
        log.info("作品迁移完成: {} 条记录, {} 条点赞关联", workCount, likeCount);
    }

    /**
     * 迁移设置数据: settings.json → t_user_settings + t_style_template
     */
    private void migrateSettings() throws Exception {
        File file = new File(JSON_DATA_PATH, "settings.json");
        if (!file.exists()) {
            log.warn("settings.json 不存在，跳过设置迁移");
            return;
        }

        JsonNode root = objectMapper.readTree(file);
        int settingsCount = 0;
        int templateCount = 0;

        var fields = root.fields();
        while (fields.hasNext()) {
            var entry = fields.next();
            String key = entry.getKey(); // 格式: settings_{userId}
            // 提取userId: "settings_u001" → "u001"
            String userId = key.startsWith("settings_") ? key.substring(9) : key;

            JsonNode settings = entry.getValue();

            // 检查是否已存在
            if (settingsMapper.selectOne(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserSettings>()
                            .eq(UserSettings::getUserId, userId)) != null) {
                log.info("设置 {} 已存在，跳过", userId);
                continue;
            }

            UserSettings us = new UserSettings();
            us.setUserId(userId);
            us.setApiUrl(settings.has("apiUrl") ? settings.get("apiUrl").asText() : "https://qweapi.com/v1");
            us.setApiKey(settings.has("apiKey") ? settings.get("apiKey").asText() : "");
            us.setDefaultWidth(settings.has("defaultWidth") ? settings.get("defaultWidth").asInt() : 512);
            us.setDefaultHeight(settings.has("defaultHeight") ? settings.get("defaultHeight").asInt() : 512);
            us.setDefaultSteps(settings.has("defaultSteps") ? settings.get("defaultSteps").asInt() : 12);
            us.setDefaultStrength(settings.has("defaultStrength")
                    ? new BigDecimal(settings.get("defaultStrength").asText()) : new BigDecimal("0.50"));
            us.setDefaultModel(settings.has("defaultModel") ? settings.get("defaultModel").asText() : "gpt-image-2");
            us.setImageFormat(settings.has("imageFormat") ? settings.get("imageFormat").asText() : "png");
            us.setCacheEnabled(settings.has("cacheEnabled") ? settings.get("cacheEnabled").asBoolean() : true);
            us.setUpdatedAt(LocalDateTime.now());

            settingsMapper.insert(us);
            settingsCount++;

            // 迁移风格模板
            if (settings.has("styleTemplates")) {
                JsonNode templates = settings.get("styleTemplates");
                for (JsonNode tpl : templates) {
                    String tplId = tpl.get("id").asText();

                    // 检查是否已存在
                    if (templateMapper.selectOne(
                            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<StyleTemplate>()
                                    .eq(StyleTemplate::getId, tplId)
                                    .eq(StyleTemplate::getUserId, userId)) != null) {
                        continue;
                    }

                    StyleTemplate st = new StyleTemplate();
                    st.setId(tplId);
                    st.setUserId(userId);
                    st.setName(tpl.get("name").asText());
                    st.setPrompt(tpl.get("prompt").asText());
                    st.setNegativePrompt(tpl.has("negativePrompt") ? tpl.get("negativePrompt").asText() : "");
                    st.setStyle(tpl.has("style") ? tpl.get("style").asText() : "插画");

                    templateMapper.insert(st);
                    templateCount++;
                }
            }
        }
        log.info("设置迁移完成: {} 条设置, {} 条风格模板", settingsCount, templateCount);
    }

    // ===== 辅助方法 =====

    private LocalDateTime parseDateTime(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return LocalDateTime.now();
        try {
            // 处理ISO 8601格式: "2026-06-03T10:45:50.805Z"
            if (dateStr.endsWith("Z")) {
                dateStr = dateStr.substring(0, dateStr.length() - 1) + "+00:00";
            }
            return LocalDateTime.parse(dateStr, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }

    private int toInt(Object value, int defaultValue) {
        if (value == null) return defaultValue;
        if (value instanceof Number) return ((Number) value).intValue();
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private BigDecimal toBigDecimal(Object value, BigDecimal defaultValue) {
        if (value == null) return defaultValue;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
