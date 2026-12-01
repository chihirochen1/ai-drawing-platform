package com.aiplatform.service;

import com.aiplatform.common.BusinessException;
import com.aiplatform.dto.ProfileUpdateRequest;
import com.aiplatform.entity.User;
import com.aiplatform.entity.Work;
import com.aiplatform.mapper.UserMapper;
import com.aiplatform.mapper.WorkMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 用户服务
 * 处理个人资料更新、统计数据查询
 * 与原Express routes/user.js 业务逻辑完全对齐
 */
@Service
public class UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private WorkMapper workMapper;

    @Autowired
    private CacheService cacheService;

    /**
     * 更新用户个人资料（昵称/头像）
     * 与原Express PUT /api/user/profile 逻辑完全对齐
     *
     * @param userId  当前登录用户ID
     * @param request 更新请求（nickname、avatar可选）
     * @return 更新后的用户信息（不含密码）
     */
    public Map<String, Object> updateProfile(String userId, ProfileUpdateRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }

        // 仅更新传入的字段（与原Express逻辑一致）
        if (request.getNickname() != null) {
            user.setNickname(request.getNickname());
        }
        if (request.getAvatar() != null) {
            user.setAvatar(request.getAvatar());
        }

        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);

        // 清除用户缓存
        cacheService.deleteCache("user:" + userId);
        // 作品 VO 内嵌了作者昵称/头像，需一并失效
        cacheService.deleteByPattern("work:page:*");
        cacheService.deleteByPattern("work:detail:*");

        return toUserVO(user);
    }

    /**
     * 获取用户统计数据
     * 与原Express GET /api/user/stats 逻辑完全对齐
     *
     * @param userId 当前登录用户ID
     * @return { totalWorks, publishedWorks, draftWorks, totalLikes, totalViews }
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getStats(String userId) {
        return cacheService.getWithCacheAside("user:stats:" + userId, 300, Map.class,
                () -> loadStats(userId));
    }

    /**
     * 统计的查库逻辑（缓存未命中时由 CacheService 回调）
     */
    private Map<String, Object> loadStats(String userId) {
        // 查询用户所有作品
        var works = workMapper.selectList(
                new LambdaQueryWrapper<Work>().eq(Work::getUserId, userId));

        int publishedWorks = 0;
        int draftWorks = 0;
        int totalLikes = 0;
        int totalViews = 0;

        for (Work w : works) {
            if ("published".equals(w.getStatus())) {
                publishedWorks++;
            } else {
                draftWorks++;
            }
            totalLikes += w.getLikes() != null ? w.getLikes() : 0;
            totalViews += w.getViews() != null ? w.getViews() : 0;
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalWorks", works.size());
        stats.put("publishedWorks", publishedWorks);
        stats.put("draftWorks", draftWorks);
        stats.put("totalLikes", totalLikes);
        stats.put("totalViews", totalViews);

        return stats;
    }

    /**
     * 将User实体转为前端VO
     */
    private Map<String, Object> toUserVO(User user) {
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", user.getId());
        vo.put("username", user.getUsername());
        vo.put("nickname", user.getNickname());
        vo.put("avatar", user.getAvatar());
        vo.put("createdAt", user.getCreatedAt());
        vo.put("updatedAt", user.getUpdatedAt());
        return vo;
    }
}
