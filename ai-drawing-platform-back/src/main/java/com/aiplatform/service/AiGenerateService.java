package com.aiplatform.service;

import com.aiplatform.common.BusinessException;
import com.aiplatform.dto.GenerateRequest;
import com.aiplatform.entity.UserSettings;
import com.aiplatform.mapper.UserSettingsMapper;
import com.aiplatform.security.AuthInterceptor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * AI图片生成服务
 * 实现异步任务队列模式，取代原Express中的内存Map taskStore
 *
 * 核心改进：
 * 1. 任务状态存储在Redis中 → 服务重启不丢失
 * 2. 多实例部署时任务状态共享
 * 3. 生成成功后自动将图片上传至OSS
 *
 * 与原Express routes/works.js generate和processTask逻辑完全对齐
 */
@Service
public class AiGenerateService {

    private static final Logger log = LoggerFactory.getLogger(AiGenerateService.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    /** 任务Redis Key前缀 */
    private static final String TASK_PREFIX = "task:";

    /** 任务TTL（秒），从配置读取，默认30分钟 */
    @Value("${ai.generate.task-ttl:1800}")
    private long taskTtlSeconds;

    /** 前端轮询间隔（秒），从配置读取，默认2秒 */
    @Value("${ai.generate.poll-interval:2}")
    private int pollInterval;

    @Autowired
    private StringRedisTemplate redisTemplate;

    /**
     * 注入自身代理，用于从 createTask 调用异步方法。
     * @Async 基于 Spring AOP 代理生效，类内部 this.processTask() 会绕过代理导致异步失效，
     * 必须通过代理对象调用。@Lazy 避免构造期循环依赖。
     */
    @Autowired
    @Lazy
    private AiGenerateService self;

    @Autowired
    private UserSettingsMapper settingsMapper;

    @Autowired
    private OssService ossService;

    @Autowired
    private WorkService workService;

    /**
     * 创建AI生成任务（立即返回taskId，异步执行生成）
     * 与原Express POST /api/works/generate 逻辑完全对齐
     *
     * @param request 生成参数
     * @param userId  当前用户ID
     * @return { taskId }
     */
    public Map<String, Object> createTask(GenerateRequest request, String userId) {
        // 从数据库读取用户AI设置
        UserSettings settings = settingsMapper.selectOne(
                new LambdaQueryWrapper<UserSettings>().eq(UserSettings::getUserId, userId));

        String apiBaseUrl = settings != null && settings.getApiUrl() != null
                ? settings.getApiUrl() : "https://qweapi.com/v1";
        String apiKey = settings != null ? settings.getApiKey() : "";

        if (apiKey == null || apiKey.isEmpty()) {
            throw BusinessException.badRequest("请先在AI设置中配置API密钥");
        }

        // 构建完整提示词（与原Express逻辑一致）
        String fullPrompt = request.getPrompt();
        if (request.getNegativePrompt() != null && !request.getNegativePrompt().isEmpty()) {
            fullPrompt += "\n\nNegative prompt: " + request.getNegativePrompt();
        }

        String model = request.getModel() != null ? request.getModel() : "gpt-image-2";
        int width = request.getWidth() != null ? request.getWidth() : 512;
        int height = request.getHeight() != null ? request.getHeight() : 512;

        // 创建任务
        String taskId = UUID.randomUUID().toString();
        try {
            Map<String, Object> task = new ConcurrentHashMap<>();
            task.put("id", taskId);
            task.put("status", "pending");
            task.put("progress", 0);
            task.put("createdAt", System.currentTimeMillis());

            Map<String, Object> params = new ConcurrentHashMap<>();
            params.put("prompt", fullPrompt);
            params.put("negativePrompt", request.getNegativePrompt() != null ? request.getNegativePrompt() : "");
            params.put("width", width);
            params.put("height", height);
            params.put("model", model);
            params.put("style", request.getStyle() != null ? request.getStyle() : "插画");
            params.put("steps", request.getSteps() != null ? request.getSteps() : 12);
            params.put("strength", request.getStrength() != null ? request.getStrength() : 0.50);
            params.put("userId", userId);
            // 参考图片（图生图模式）
            if (request.getImage() != null && !request.getImage().isEmpty()) {
                params.put("image", request.getImage());
            }
            task.put("params", params);

            // 存储到Redis（替代内存Map）
            String taskKey = TASK_PREFIX + taskId;
            redisTemplate.opsForValue().set(taskKey,
                    objectMapper.writeValueAsString(task),
                    taskTtlSeconds, TimeUnit.SECONDS);

            // 异步执行生成（不阻塞HTTP响应）
            // 必须经由 Spring 代理调用，直接 this.processTask() 会绕过 @Async 变成同步执行
            self.processTask(taskId, apiBaseUrl, apiKey);

        } catch (Exception e) {
            log.error("创建任务失败", e);
            throw BusinessException.badRequest("任务创建失败: " + e.getMessage());
        }

        // 将轮询间隔一并返回，前端据此设置轮询频率，避免前后端各写一份
        Map<String, Object> response = new java.util.LinkedHashMap<>();
        response.put("taskId", taskId);
        response.put("pollInterval", pollInterval);
        return response;
    }

    /**
     * 查询任务状态
     * 与原Express GET /api/works/task/:taskId 逻辑完全对齐
     */
    public Map<String, Object> getTaskStatus(String taskId) {
        String taskKey = TASK_PREFIX + taskId;
        String json = redisTemplate.opsForValue().get(taskKey);

        if (json == null) {
            throw BusinessException.notFound("任务不存在或已过期");
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> task = objectMapper.readValue(json, Map.class);

            // 归属校验：任务参数里记录了创建者，非本人不得查看生成结果
            String currentUserId = AuthInterceptor.getCurrentUserId();
            Object paramsObj = task.get("params");
            String taskOwnerId = paramsObj instanceof Map<?, ?> params
                    ? String.valueOf(params.get("userId")) : null;
            if (currentUserId == null || !currentUserId.equals(taskOwnerId)) {
                throw BusinessException.forbidden("无权查看此任务");
            }

            // 使用 LinkedHashMap 而非 ConcurrentHashMap（ConcurrentHashMap 不允许 null 值，
            // 而处于 processing/failed 状态的任务可能没有 result/error 字段）
            Map<String, Object> result = new java.util.LinkedHashMap<>();
            result.put("taskId", task.get("id"));
            result.put("status", task.get("status"));
            result.put("progress", task.get("progress"));
            if (task.containsKey("result")) {
                result.put("result", task.get("result"));
            }
            if (task.containsKey("error")) {
                result.put("error", task.get("error"));
            }

            return result;
        } catch (Exception e) {
            log.error("任务状态读取失败, taskId={}, json={}", taskId, json, e);
            throw BusinessException.badRequest("任务状态读取失败");
        }
    }

    /**
     * 异步执行AI生成任务
     * 与原Express processTask() 逻辑完全对齐
     */
    @Async
    public void processTask(String taskId, String apiBaseUrl, String apiKey) {
        String taskKey = TASK_PREFIX + taskId;
        long startTime = System.currentTimeMillis();

        try {
            // 更新状态为 processing
            updateTask(taskId, "processing", 10);
            updateTask(taskId, "processing", 30);

            // 获取任务参数
            String json = redisTemplate.opsForValue().get(taskKey);
            if (json == null) return;

            @SuppressWarnings("unchecked")
            Map<String, Object> task = objectMapper.readValue(json, Map.class);
            @SuppressWarnings("unchecked")
            Map<String, Object> params = (Map<String, Object>) task.get("params");

            String prompt = (String) params.get("prompt");
            int width = ((Number) params.getOrDefault("width", 512)).intValue();
            int height = ((Number) params.getOrDefault("height", 512)).intValue();
            String model = (String) params.getOrDefault("model", "gpt-image-2");

            // 调用OpenAI兼容的图片生成API（与原Express逻辑完全对齐）
            Map<String, Object> requestBody = new ConcurrentHashMap<>();
            requestBody.put("model", model);
            requestBody.put("prompt", prompt);
            requestBody.put("n", 1);
            requestBody.put("size", width + "x" + height);

            // 图生图模式：附加参考图片
            String referenceImage = (String) params.get("image");
            if (referenceImage != null && !referenceImage.isEmpty()) {
                requestBody.put("image", referenceImage);
                log.info("[Task {}] 图生图模式，参考图大小: {} chars", taskId, referenceImage.length());
            }

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(30))
                    .build();

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(apiBaseUrl + "/images/generations"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestBody)))
                    .build();

            updateTask(taskId, "processing", 70);

            HttpResponse<String> httpResponse = client.send(httpRequest,
                    HttpResponse.BodyHandlers.ofString());

            @SuppressWarnings("unchecked")
            Map<String, Object> result = objectMapper.readValue(httpResponse.body(), Map.class);

            if (httpResponse.statusCode() != 200) {
                // 提取错误信息（与原Express逻辑完全对齐）
                String errMsg;
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> err = (Map<String, Object>) result.get("error");
                    errMsg = err != null ? (String) err.get("message")
                            : (String) result.getOrDefault("message",
                                    objectMapper.writeValueAsString(result));
                } catch (Exception e) {
                    errMsg = result.toString();
                }
                throw new RuntimeException(errMsg);
            }

            // 提取图片URL（兼容多种返回格式，与原Express逻辑完全对齐）
            String imageUrl = null;
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> dataList = (List<Map<String, Object>>) result.get("data");
            if (dataList != null && !dataList.isEmpty()) {
                Map<String, Object> first = dataList.get(0);
                imageUrl = (String) first.get("url");
                if (imageUrl == null) {
                    imageUrl = (String) first.get("b64_json");
                }
            }
            if (imageUrl == null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> images = (List<Map<String, Object>>) result.get("images");
                if (images != null && !images.isEmpty()) {
                    imageUrl = (String) images.get(0).get("url");
                }
            }
            if (imageUrl == null) {
                @SuppressWarnings("unchecked")
                List<Object> output = (List<Object>) result.get("output");
                if (output != null && !output.isEmpty()) {
                    imageUrl = output.get(0).toString();
                }
            }

            if (imageUrl == null) {
                log.error("API返回格式异常: {}", httpResponse.body().substring(0, Math.min(500, httpResponse.body().length())));
                throw new RuntimeException("API返回数据格式异常，未找到图片");
            }

            // 将图片上传至OSS（新增功能，解决外部链接失效问题）
            String ossUrl = ossService.uploadFromUrl(imageUrl);

            // 自动保存为草稿作品（含所有生成参数，方便后续编辑）
            String userId = (String) params.getOrDefault("userId", "");
            String style = (String) params.getOrDefault("style", "插画");
            int steps = ((Number) params.getOrDefault("steps", 12)).intValue();
            double strength = ((Number) params.getOrDefault("strength", 0.50)).doubleValue();
            String negativePrompt = (String) params.getOrDefault("negativePrompt", "");

            String workId = null;
            if (!userId.isEmpty()) {
                try {
                    com.aiplatform.dto.WorkCreateRequest workReq = new com.aiplatform.dto.WorkCreateRequest();
                    workReq.setTitle("AI创作_" + taskId.substring(0, 8));
                    workReq.setImageUrl(ossUrl);
                    workReq.setPrompt(prompt);
                    workReq.setNegativePrompt(negativePrompt);
                    workReq.setStyle(style);
                    workReq.setWidth(width);
                    workReq.setHeight(height);
                    workReq.setSteps(steps);
                    workReq.setStrength(java.math.BigDecimal.valueOf(strength));
                    workReq.setModel(model);
                    workReq.setStatus("draft");
                    Map<String, Object> saved = workService.createWork(workReq, userId);
                    workId = (String) saved.get("id");
                    log.info("[Task {}] 自动保存草稿作品: {}", taskId, workId);
                } catch (Exception e) {
                    log.warn("[Task {}] 自动保存草稿失败（不影响生成结果）: {}", taskId, e.getMessage());
                }
            }

            // 任务完成
            double elapsed = (System.currentTimeMillis() - startTime) / 1000.0;
            String elapsedStr = String.format("%.1f", elapsed) + "s";

            Map<String, Object> taskResult = new ConcurrentHashMap<>();
            taskResult.put("imageUrl", ossUrl);
            taskResult.put("generateTime", elapsedStr);
            if (workId != null) {
                taskResult.put("workId", workId);
            }

            task.put("status", "completed");
            task.put("progress", 100);
            task.put("result", taskResult);
            redisTemplate.opsForValue().set(taskKey,
                    objectMapper.writeValueAsString(task),
                    taskTtlSeconds, TimeUnit.SECONDS);

            log.info("[Task {}] 完成，耗时 {}", taskId, elapsedStr);

        } catch (Exception e) {
            log.error("[Task {}] 失败: {}", taskId, e.getMessage());

            try {
                updateTaskResult(taskId, "failed", 0, null, e.getMessage());
            } catch (Exception ex) {
                log.error("更新任务失败状态异常", ex);
            }
        }
    }

    /**
     * 更新任务进度
     */
    private void updateTask(String taskId, String status, int progress) {
        try {
            String taskKey = TASK_PREFIX + taskId;
            String json = redisTemplate.opsForValue().get(taskKey);
            if (json == null) return;

            @SuppressWarnings("unchecked")
            Map<String, Object> task = objectMapper.readValue(json, Map.class);
            task.put("status", status);
            task.put("progress", progress);
            redisTemplate.opsForValue().set(taskKey,
                    objectMapper.writeValueAsString(task),
                    taskTtlSeconds, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("更新任务状态失败: {}", e.getMessage());
        }
    }

    /**
     * 更新任务结果（完成或失败）
     */
    private void updateTaskResult(String taskId, String status, int progress,
                                   Map<String, Object> result, String error) {
        try {
            String taskKey = TASK_PREFIX + taskId;
            String json = redisTemplate.opsForValue().get(taskKey);
            if (json == null) return;

            @SuppressWarnings("unchecked")
            Map<String, Object> task = objectMapper.readValue(json, Map.class);
            task.put("status", status);
            task.put("progress", progress);
            if (result != null) task.put("result", result);
            if (error != null) task.put("error", error);
            redisTemplate.opsForValue().set(taskKey,
                    objectMapper.writeValueAsString(task),
                    taskTtlSeconds, TimeUnit.SECONDS);
        } catch (Exception ex) {
            log.warn("更新任务结果失败: {}", ex.getMessage());
        }
    }
}
