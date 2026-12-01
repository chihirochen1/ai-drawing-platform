package com.aiplatform.service;

import com.aiplatform.common.BusinessException;
import com.aiplatform.common.PageResult;
import com.aiplatform.dto.WorkCreateRequest;
import com.aiplatform.dto.WorkUpdateRequest;
import com.aiplatform.entity.User;
import com.aiplatform.entity.Work;
import com.aiplatform.entity.WorkLike;
import com.aiplatform.mapper.UserMapper;
import com.aiplatform.mapper.WorkLikeMapper;
import com.aiplatform.mapper.WorkMapper;
import com.aiplatform.security.AuthInterceptor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 作品服务
 * 处理作品的CRUD、搜索、分页、点赞、发布/取消发布等业务
 * 与原Express routes/works.js 业务逻辑完全对齐
 */
@Service
public class WorkService {

    @Autowired
    private WorkMapper workMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private WorkLikeMapper workLikeMapper;

    @Autowired
    private CacheService cacheService;

    /**
     * 获取作品列表（分页+搜索+筛选+排序）
     * 与原Express GET /api/works 逻辑完全对齐
     *
     * @param page     页码，默认1
     * @param pageSize 每页条数，默认12
     * @param keyword  搜索关键词（匹配标题和提示词）
     * @param sort     排序方式：latest(默认)/popular
     * @param style    风格筛选
     * @param userId   用户筛选（有值时显示该用户所有状态的作品，无值仅显示published）
     * @param status   状态筛选（仅当指定userId时生效：all/published/draft，默认all不筛选）
     * @return 分页作品列表（含作者昵称/头像）
     */
    public PageResult<Map<String, Object>> getWorks(int page, int pageSize, String keyword,
                                                      String sort, String style, String userId,
                                                      String status) {
        // 分页参数钳制：负数会生成非法 LIMIT，超大值会一次拉全表
        final int safePage = Math.max(1, page);
        final int safePageSize = Math.min(100, Math.max(1, pageSize));

        // 权限收敛：列表接口是公开的，只有"本人查看自己的非公开作品"才允许。
        // 匿名或跨用户请求一律降级为只看 published，防止拖库他人草稿。
        String currentUserId = AuthInterceptor.getCurrentUserId();
        boolean isOwnPrivateQuery = userId != null && !userId.isEmpty()
                && userId.equals(currentUserId)
                && status != null && !"published".equals(status);

        String effectiveStatus;
        if (!isOwnPrivateQuery) {
            effectiveStatus = "published";
            // 跨用户请求按 userId 筛选时仍可见其已发布作品，保留 userId；
            // 但匿名请求若想借 userId+status 绕过，status 已被强制 published。
        } else {
            effectiveStatus = status;
        }

        // 缓存Key必须包含降级后的全部查询参数 + 当前用户ID：
        // isLiked 是用户维度数据，不同用户不能共用同一份缓存
        String viewerId = currentUserId == null ? "anonymous" : currentUserId;
        String cacheKey = "work:page:" + safePage + ":" + safePageSize + ":" + keyword + ":"
                + sort + ":" + style + ":" + userId + ":" + effectiveStatus + ":" + viewerId;

        return cacheService.getWithCacheAside(cacheKey, 300, PageResult.class,
                () -> queryWorks(safePage, safePageSize, keyword, sort, style, userId, effectiveStatus));
    }

    /**
     * 作品列表的查库逻辑（缓存未命中时由 CacheService 回调）
     */
    @SuppressWarnings("unchecked")
    private PageResult<Map<String, Object>> queryWorks(int page, int pageSize, String keyword,
                                                        String sort, String style, String userId,
                                                        String status) {
        LambdaQueryWrapper<Work> wrapper = new LambdaQueryWrapper<>();

        // 关键词搜索（匹配标题和提示词，与原Express逻辑一致）
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w
                    .like(Work::getTitle, keyword)
                    .or()
                    .like(Work::getPrompt, keyword));
        }

        // 风格筛选
        if (style != null && !style.isEmpty()) {
            wrapper.eq(Work::getStyle, style);
        }

        // 用户筛选
        if (userId != null && !userId.isEmpty()) {
            wrapper.eq(Work::getUserId, userId);
            // 当查看个人作品时，支持按状态筛选（服务端分页）
            if (status != null && !status.isEmpty() && !"all".equals(status)) {
                wrapper.eq(Work::getStatus, status);
            }
        } else {
            // 广场只显示已发布作品
            wrapper.eq(Work::getStatus, "published");
        }

        // 排序
        if ("popular".equals(sort)) {
            wrapper.orderByDesc(Work::getLikes);
        } else {
            // 默认按创建时间倒序
            wrapper.orderByDesc(Work::getCreatedAt);
        }

        // 分页查询
        Page<Work> pageObj = new Page<>(page, pageSize);
        IPage<Work> result = workMapper.selectPage(pageObj, wrapper);

        // 批量预取作者信息，避免每条作品查一次用户表（N+1）
        List<String> authorIds = result.getRecords().stream()
                .map(Work::getUserId)
                .filter(id -> id != null && !id.isEmpty())
                .distinct()
                .toList();
        Map<String, User> authorMap = authorIds.isEmpty()
                ? Map.of()
                : userMapper.selectBatchIds(authorIds).stream()
                        .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));

        // 批量查询当前用户对本页作品的点赞状态（未登录则全部 false）
        String viewerId = AuthInterceptor.getCurrentUserId();
        Set<String> likedIds = new HashSet<>();
        List<String> workIds = result.getRecords().stream().map(Work::getId).toList();
        if (viewerId != null && !workIds.isEmpty()) {
            likedIds.addAll(workLikeMapper.selectLikedWorkIds(viewerId, workIds));
        }

        List<Map<String, Object>> list = result.getRecords().stream()
                .map(w -> toWorkVO(w, authorMap, likedIds))
                .collect(Collectors.toList());

        return new PageResult<>(list, result.getTotal(), page, pageSize);
    }

    /**
     * 获取作品详情（增加浏览量）
     * 与原Express GET /api/works/:id 逻辑完全对齐
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getWorkDetail(String workId) {
        String cacheKey = "work:detail:" + workId;

        // 缓存作品主体信息（含作者），TTL 比列表短，降低更新后短暂不一致的窗口
        Map<String, Object> vo = cacheService.getWithCacheAside(cacheKey, 120, Map.class,
                () -> loadWorkDetail(workId));

        // 浏览量是写操作，必须每次落到DB。用原子自增避免并发丢失更新，
        // 也避免整实体 updateById 覆盖并发期间其他请求对标题/状态的修改。
        Work work = workMapper.selectById(workId);
        if (work == null) {
            // 缓存命中但作品已被删除 → 清掉陈旧缓存并报错（M2）
            cacheService.deleteCache(cacheKey);
            throw BusinessException.notFound("作品不存在");
        }
        // 先原子 +1 再读回最新值，保证返回给前端的 views 准确
        workMapper.incrementViews(workId);
        Work refreshed = workMapper.selectById(workId);
        int newViews = refreshed != null && refreshed.getViews() != null ? refreshed.getViews() : 1;
        vo.put("views", newViews);
        cacheService.setCache(cacheKey, vo, 120);
        // totalViews 是作者统计数据，需失效
        cacheService.deleteCache("user:stats:" + work.getUserId());

        return vo;
    }

    /**
     * 详情接口的查库逻辑（缓存未命中时由 CacheService 回调）
     * 不在此处更新浏览量，避免与 getWorkDetail 里的计数逻辑重复
     */
    private Map<String, Object> loadWorkDetail(String workId) {
        Work work = workMapper.selectById(workId);
        if (work == null) {
            throw BusinessException.notFound("作品不存在");
        }
        return toWorkVO(work);
    }

    /**
     * 创建/保存作品
     * 与原Express POST /api/works 逻辑完全对齐
     */
    public Map<String, Object> createWork(WorkCreateRequest request, String userId) {
        Work work = new Work();
        work.setId(UUID.randomUUID().toString());
        work.setUserId(userId);
        work.setTitle(request.getTitle() != null ? request.getTitle() : "未命名作品");
        work.setImageUrl(request.getImageUrl() != null ? request.getImageUrl() : "");
        work.setPrompt(request.getPrompt() != null ? request.getPrompt() : "");
        work.setNegativePrompt(request.getNegativePrompt() != null ? request.getNegativePrompt() : "");
        work.setStyle(request.getStyle() != null ? request.getStyle() : "插画");
        work.setWidth(request.getWidth() != null ? request.getWidth() : 512);
        work.setHeight(request.getHeight() != null ? request.getHeight() : 512);
        work.setSteps(request.getSteps() != null ? request.getSteps() : 12);
        work.setStrength(request.getStrength() != null ? request.getStrength() : new BigDecimal("0.50"));
        work.setModel(request.getModel() != null ? request.getModel() : "gpt-image-2");
        work.setStatus(request.getStatus() != null ? request.getStatus() : "draft");
        work.setLikes(0);
        work.setViews(0);
        work.setCreatedAt(LocalDateTime.now());
        work.setUpdatedAt(LocalDateTime.now());

        workMapper.insert(work);

        // 清除用户作品列表缓存与统计数据缓存
        cacheService.deleteByPattern("work:page:*");
        cacheService.deleteCache("user:stats:" + userId);

        return toWorkVO(work);
    }

    /**
     * 更新作品（含所有权验证）
     * 与原Express PUT /api/works/:id 逻辑完全对齐
     */
    public Map<String, Object> updateWork(String workId, WorkUpdateRequest request, String userId) {
        Work work = workMapper.selectById(workId);
        if (work == null) {
            throw BusinessException.notFound("作品不存在");
        }
        if (!work.getUserId().equals(userId)) {
            throw BusinessException.forbidden("无权修改此作品");
        }

        // 仅更新非null字段（与原Express update逻辑一致）
        if (request.getTitle() != null) work.setTitle(request.getTitle());
        if (request.getImageUrl() != null) work.setImageUrl(request.getImageUrl());
        if (request.getPrompt() != null) work.setPrompt(request.getPrompt());
        if (request.getNegativePrompt() != null) work.setNegativePrompt(request.getNegativePrompt());
        if (request.getStyle() != null) work.setStyle(request.getStyle());
        if (request.getWidth() != null) work.setWidth(request.getWidth());
        if (request.getHeight() != null) work.setHeight(request.getHeight());
        if (request.getSteps() != null) work.setSteps(request.getSteps());
        if (request.getStrength() != null) work.setStrength(request.getStrength());
        if (request.getModel() != null) work.setModel(request.getModel());
        if (request.getStatus() != null) work.setStatus(request.getStatus());

        work.setUpdatedAt(LocalDateTime.now());
        workMapper.updateById(work);

        // 清除缓存
        cacheService.deleteCache("work:detail:" + workId);
        cacheService.deleteByPattern("work:page:*");
        cacheService.deleteCache("user:stats:" + work.getUserId());

        return toWorkVO(work);
    }

    /**
     * 删除作品（含所有权验证）
     * 与原Express DELETE /api/works/:id 逻辑完全对齐
     */
    @Transactional
    public void deleteWork(String workId, String userId) {
        Work work = workMapper.selectById(workId);
        if (work == null) {
            throw BusinessException.notFound("作品不存在");
        }
        if (!work.getUserId().equals(userId)) {
            throw BusinessException.forbidden("无权删除此作品");
        }

        // 删除关联的点赞记录
        workLikeMapper.deleteByWorkId(workId);
        // 删除作品
        workMapper.deleteById(workId);

        // 清除缓存
        cacheService.deleteCache("work:detail:" + workId);
        cacheService.deleteByPattern("work:page:*");
        cacheService.deleteCache("user:stats:" + work.getUserId());
    }

    /**
     * 批量删除作品
     * 与原Express POST /api/works/batch-delete 逻辑完全对齐
     * 注意：只删除属于当前用户的作品（与原逻辑一致：!ids.includes(w.id) || w.userId !== req.user.id）
     */
    @Transactional
    public void batchDelete(List<String> ids, String userId) {
        if (ids == null || ids.isEmpty()) {
            throw BusinessException.badRequest("请选择要删除的作品");
        }

        // 只删除属于当前用户的作品
        List<Work> works = workMapper.selectBatchIds(ids);
        List<String> toDelete = works.stream()
                .filter(w -> w.getUserId().equals(userId))
                .map(Work::getId)
                .toList();

        if (!toDelete.isEmpty()) {
            // 删除关联点赞
            workLikeMapper.deleteByWorkIds(toDelete);
            // 批量删除作品
            workMapper.deleteBatchIds(toDelete);
        }

        cacheService.deleteByPattern("work:page:*");
        cacheService.deleteCache("user:stats:" + userId);
        // 逐个清掉被删作品的详情缓存，避免 120s 内还能读到已删除作品
        for (String id : toDelete) {
            cacheService.deleteCache("work:detail:" + id);
        }
    }

    /**
     * 发布作品
     * 与原Express PUT /api/works/:id/publish 逻辑完全对齐
     */
    public Map<String, Object> publishWork(String workId, String userId) {
        Work work = workMapper.selectById(workId);
        if (work == null) throw BusinessException.notFound("作品不存在");
        if (!work.getUserId().equals(userId)) throw BusinessException.forbidden("无权操作");

        work.setStatus("published");
        work.setUpdatedAt(LocalDateTime.now());
        workMapper.updateById(work);

        cacheService.deleteCache("work:detail:" + workId);
        cacheService.deleteByPattern("work:page:*");
        cacheService.deleteCache("user:stats:" + work.getUserId());

        return toWorkVO(work);
    }

    /**
     * 取消发布作品
     * 与原Express PUT /api/works/:id/unpublish 逻辑完全对齐
     */
    public Map<String, Object> unpublishWork(String workId, String userId) {
        Work work = workMapper.selectById(workId);
        if (work == null) throw BusinessException.notFound("作品不存在");
        if (!work.getUserId().equals(userId)) throw BusinessException.forbidden("无权操作");

        work.setStatus("draft");
        work.setUpdatedAt(LocalDateTime.now());
        workMapper.updateById(work);

        cacheService.deleteCache("work:detail:" + workId);
        cacheService.deleteByPattern("work:page:*");
        cacheService.deleteCache("user:stats:" + work.getUserId());

        return toWorkVO(work);
    }

    /**
     * 点赞/取消点赞
     * 与原Express POST /api/works/:id/like 逻辑完全对齐
     * 使用独立的 t_work_like 表替代原 likedBy 数组
     */
    @Transactional
    public Map<String, Object> toggleLike(String workId, String userId) {
        Work work = workMapper.selectById(workId);
        if (work == null) throw BusinessException.notFound("作品不存在");

        // 检查是否已点赞
        WorkLike query = new WorkLike();
        query.setWorkId(workId);
        query.setUserId(userId);
        WorkLike existing = workLikeMapper.selectOne(query);

        boolean isLiked;
        int delta;
        if (existing == null) {
            // 点赞
            WorkLike like = new WorkLike();
            like.setWorkId(workId);
            like.setUserId(userId);
            like.setCreatedAt(LocalDateTime.now());
            workLikeMapper.insert(like);
            isLiked = true;
            delta = 1;
        } else {
            // 取消点赞
            WorkLike toDelete = new WorkLike();
            toDelete.setWorkId(workId);
            toDelete.setUserId(userId);
            workLikeMapper.delete(toDelete);
            isLiked = false;
            delta = -1;
        }

        // 原子更新点赞数，避免并发点赞丢失；也不覆盖作者并发修改的其他字段
        workMapper.incrementLikes(workId, delta);
        Work refreshed = workMapper.selectById(workId);
        int newLikes = refreshed != null && refreshed.getLikes() != null ? refreshed.getLikes() : 0;

        cacheService.deleteCache("work:detail:" + workId);
        // 点赞数也会出现在列表页（popular 排序依赖 likes），一并失效
        cacheService.deleteByPattern("work:page:*");
        // totalLikes 是作品作者的统计数据
        cacheService.deleteCache("user:stats:" + work.getUserId());

        Map<String, Object> result = new HashMap<>();
        result.put("likes", newLikes);
        result.put("isLiked", isLiked);
        return result;
    }

    /**
     * 将Work实体转换为前端需要的VO（含作者信息）
     */
    private Map<String, Object> toWorkVO(Work work) {
        // 单条场景：查一次作者与点赞状态即可
        Map<String, User> authorMap = new HashMap<>();
        if (work.getUserId() != null) {
            User author = userMapper.selectById(work.getUserId());
            if (author != null) {
                authorMap.put(work.getUserId(), author);
            }
        }
        Set<String> likedIds = new HashSet<>();
        String viewerId = AuthInterceptor.getCurrentUserId();
        if (viewerId != null && work.getId() != null) {
            WorkLike query = new WorkLike();
            query.setWorkId(work.getId());
            query.setUserId(viewerId);
            if (workLikeMapper.selectOne(query) != null) {
                likedIds.add(work.getId());
            }
        }
        return toWorkVO(work, authorMap, likedIds);
    }

    /**
     * 列表场景：使用预先批量查询的作者 Map 与点赞集合，避免 N+1
     */
    private Map<String, Object> toWorkVO(Work work, Map<String, User> authorMap, Set<String> likedIds) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", work.getId());
        vo.put("userId", work.getUserId());
        vo.put("title", work.getTitle());
        vo.put("imageUrl", work.getImageUrl());
        vo.put("prompt", work.getPrompt());
        vo.put("negativePrompt", work.getNegativePrompt());
        vo.put("style", work.getStyle());
        vo.put("width", work.getWidth());
        vo.put("height", work.getHeight());
        vo.put("steps", work.getSteps());
        vo.put("strength", work.getStrength());
        vo.put("model", work.getModel());
        vo.put("status", work.getStatus());
        vo.put("likes", work.getLikes());
        vo.put("isLiked", likedIds != null && work.getId() != null && likedIds.contains(work.getId()));
        vo.put("views", work.getViews());
        vo.put("createdAt", work.getCreatedAt());
        vo.put("updatedAt", work.getUpdatedAt());

        // 关联作者信息（从预取的 Map 中取，避免 N+1）
        User author = work.getUserId() == null ? null : authorMap.get(work.getUserId());
        vo.put("authorNickname", author != null ? author.getNickname() : "未知用户");
        vo.put("authorAvatar", author != null ? author.getAvatar() : "");

        return vo;
    }
}
