package com.aiplatform.controller;

import com.aiplatform.annotation.NoAuth;
import com.aiplatform.annotation.RateLimit;
import com.aiplatform.common.PageResult;
import com.aiplatform.common.Result;
import com.aiplatform.dto.BatchDeleteRequest;
import com.aiplatform.dto.GenerateRequest;
import com.aiplatform.dto.WorkCreateRequest;
import com.aiplatform.dto.WorkUpdateRequest;
import com.aiplatform.security.AuthInterceptor;
import com.aiplatform.service.AiGenerateService;
import com.aiplatform.service.WorkService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 作品接口控制器
 * 路由前缀: /api/works
 * 与原Express routes/works.js 路由完全对齐
 *
 * 重要：/task/:taskId 路由必须定义在 /:id 之前（与原Express路由注册顺序一致）
 *
 * 端点对应关系:
 * - GET    /api/works                  → getWorks()
 * - GET    /api/works/task/:taskId     → getTaskStatus()   (必须在/:id之前)
 * - GET    /api/works/:id              → getWorkDetail()
 * - POST   /api/works                  → createWork()
 * - PUT    /api/works/:id              → updateWork()
 * - DELETE /api/works/:id              → deleteWork()
 * - POST   /api/works/batch-delete     → batchDelete()
 * - PUT    /api/works/:id/publish      → publishWork()
 * - PUT    /api/works/:id/unpublish    → unpublishWork()
 * - POST   /api/works/:id/like         → toggleLike()
 * - POST   /api/works/generate         → generateImage()
 */
@RestController
@RequestMapping("/api/works")
public class WorkController {

    @Autowired
    private WorkService workService;

    @Autowired
    private AiGenerateService aiGenerateService;

    /**
     * 获取作品列表
     * 原Express: GET /api/works
     * 查询参数: page, pageSize, keyword, sort, style, userId, status
     */
    @NoAuth
    @GetMapping
    public Result<PageResult<Map<String, Object>>> getWorks(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int pageSize,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "") String style,
            @RequestParam(defaultValue = "") String userId,
            @RequestParam(defaultValue = "all") String status) {

        PageResult<Map<String, Object>> data = workService.getWorks(page, pageSize, keyword, sort, style, userId, status);
        return Result.ok(data);
    }

    /**
     * 查询AI生成任务状态（异步轮询接口）
     * 原Express: GET /api/works/task/:taskId
     * 重要：此路由必须在 GET /:id 之前注册，否则Express/SpringMVC会将"task"当作:id的值
     */
    @GetMapping("/task/{taskId}")
    public Result<Map<String, Object>> getTaskStatus(@PathVariable String taskId) {
        Map<String, Object> data = aiGenerateService.getTaskStatus(taskId);
        return Result.ok(data);
    }

    /**
     * 获取作品详情
     * 原Express: GET /api/works/:id
     * 增加浏览量
     */
    @NoAuth
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getWorkDetail(@PathVariable("id") String workId) {
        Map<String, Object> data = workService.getWorkDetail(workId);
        return Result.ok(data);
    }

    /**
     * 创建/保存作品
     * 原Express: POST /api/works
     */
    @PostMapping
    public Result<Map<String, Object>> createWork(@RequestBody WorkCreateRequest request) {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = workService.createWork(request, userId);
        return Result.ok("保存成功", data);
    }

    /**
     * 更新作品
     * 原Express: PUT /api/works/:id
     */
    @PutMapping("/{id}")
    public Result<Map<String, Object>> updateWork(@PathVariable("id") String workId,
                                                   @RequestBody WorkUpdateRequest request) {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = workService.updateWork(workId, request, userId);
        return Result.ok("更新成功", data);
    }

    /**
     * 删除作品
     * 原Express: DELETE /api/works/:id
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteWork(@PathVariable("id") String workId) {
        String userId = AuthInterceptor.getCurrentUserId();
        workService.deleteWork(workId, userId);
        return Result.ok("删除成功");
    }

    /**
     * 批量删除作品
     * 原Express: POST /api/works/batch-delete
     */
    @PostMapping("/batch-delete")
    public Result<Void> batchDelete(@Valid @RequestBody BatchDeleteRequest request) {
        String userId = AuthInterceptor.getCurrentUserId();
        workService.batchDelete(request.getIds(), userId);
        return Result.ok("批量删除成功");
    }

    /**
     * 发布作品
     * 原Express: PUT /api/works/:id/publish
     */
    @PutMapping("/{id}/publish")
    public Result<Map<String, Object>> publishWork(@PathVariable("id") String workId) {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = workService.publishWork(workId, userId);
        return Result.ok("发布成功", data);
    }

    /**
     * 取消发布作品
     * 原Express: PUT /api/works/:id/unpublish
     */
    @PutMapping("/{id}/unpublish")
    public Result<Void> unpublishWork(@PathVariable("id") String workId) {
        String userId = AuthInterceptor.getCurrentUserId();
        workService.unpublishWork(workId, userId);
        return Result.ok("已取消发布");
    }

    /**
     * 点赞/取消点赞
     * 原Express: POST /api/works/:id/like
     */
    @PostMapping("/{id}/like")
    public Result<Map<String, Object>> toggleLike(@PathVariable("id") String workId) {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = workService.toggleLike(workId, userId);
        return Result.ok(
                Boolean.TRUE.equals(data.get("isLiked")) ? "点赞成功" : "已取消点赞",
                data);
    }

    /**
     * AI生成图片（异步模式）
     * 原Express: POST /api/works/generate
     * 立即返回taskId，前端通过 GET /api/works/task/:taskId 轮询
     */
    @RateLimit(key = "generate", limit = 50, window = 86400, type = RateLimit.LimitType.USER,
               message = "今日AI绘图次数已用完，请明天再试")
    @PostMapping("/generate")
    public Result<Map<String, Object>> generateImage(@Valid @RequestBody GenerateRequest request) {
        String userId = AuthInterceptor.getCurrentUserId();
        Map<String, Object> data = aiGenerateService.createTask(request, userId);
        return Result.ok("任务已创建", data);
    }
}
