package com.aiplatform.service;

import com.aiplatform.common.BusinessException;
import com.aiplatform.dto.LoginRequest;
import com.aiplatform.dto.PasswordChangeRequest;
import com.aiplatform.dto.RegisterRequest;
import com.aiplatform.dto.ResetPasswordRequest;
import com.aiplatform.entity.User;
import com.aiplatform.mapper.UserMapper;
import com.aiplatform.security.JwtUtil;
import com.aiplatform.security.TokenBlacklistService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 认证服务
 * 处理用户登录、注册、个人信息获取、密码修改等业务
 *
 * 与原Express routes/auth.js 业务逻辑完全对齐
 * 改进点：
 * - 密码使用BCrypt加密存储（原明文存储）
 * - Token使用标准JWT（原base64编码）
 * - 支持双Token机制
 */
@Service
public class AuthService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TokenBlacklistService tokenBlacklistService;

    @Autowired
    private CacheService cacheService;

    @Autowired
    private EmailCodeService emailCodeService;

    /**
     * 用户登录
     * 比对BCrypt加密密码，返回JWT令牌
     *
     * @param request 登录请求（用户名+密码）
     * @return { token, refreshToken, user }
     */
    public Map<String, Object> login(LoginRequest request) {
        if (request.getUsername() == null || request.getUsername().isEmpty() ||
            request.getPassword() == null || request.getPassword().isEmpty()) {
            throw BusinessException.badRequest("账号和密码不能为空");
        }

        // 查询用户
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, request.getUsername()));

        if (user == null) {
            throw BusinessException.badRequest("账号不存在");
        }

        // BCrypt密码比对（替代原明文比较 user.password !== password）
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw BusinessException.badRequest("密码错误");
        }

        // 生成JWT双令牌
        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getUsername());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), user.getUsername());

        // 构建响应（与原Express响应格式一致，token字段包含accessToken）
        Map<String, Object> result = new HashMap<>();
        result.put("token", accessToken);
        result.put("refreshToken", refreshToken);  // 前端可忽略此字段
        result.put("user", toUserVO(user));

        return result;
    }

    /**
     * 用户注册
     * 密码使用BCrypt加密后存储，返回JWT令牌
     *
     * @param request 注册请求
     * @return { token, refreshToken, user }
     */
    public Map<String, Object> register(RegisterRequest request) {
        // 校验完整信息
        if (request.getEmail() == null || request.getEmail().isEmpty() ||
            request.getPassword() == null || request.getPassword().isEmpty() ||
            request.getNickname() == null || request.getNickname().isEmpty()) {
            throw BusinessException.badRequest("请填写完整信息");
        }

        // 密码长度校验（与原逻辑一致）
        if (request.getPassword().length() < 6) {
            throw BusinessException.badRequest("密码长度不能少于6位");
        }

        // 邮箱验证码校验（通过后验证码立即失效）
        emailCodeService.verifyCode(request.getEmail(), request.getCode());

        // 邮箱即账号：检查是否已注册
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, request.getEmail()));
        if (count > 0) {
            throw BusinessException.badRequest("该邮箱已被注册");
        }

        // 创建用户
        User user = new User();
        user.setId(UUID.randomUUID().toString());
        user.setUsername(request.getUsername());
        // BCrypt加密密码（替代原明文存储）
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname());
        user.setAvatar("");
        user.setCreatedAt(LocalDateTime.now());

        userMapper.insert(user);

        // 生成JWT令牌
        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getUsername());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), user.getUsername());

        Map<String, Object> result = new HashMap<>();
        result.put("token", accessToken);
        result.put("refreshToken", refreshToken);
        result.put("user", toUserVO(user));

        return result;
    }

    /**
     * 获取当前用户信息
     *
     * @param userId 当前登录用户ID
     * @return 用户信息（不含密码）
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getUserInfo(String userId) {
        // 与 UserService.updateProfile 的失效 key 保持一致
        return cacheService.getWithCacheAside("user:" + userId, 300, Map.class,
                () -> loadUserInfo(userId));
    }

    /**
     * 用户信息的查库逻辑（缓存未命中时由 CacheService 回调）
     */
    private Map<String, Object> loadUserInfo(String userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return toUserVO(user);
    }

    /**
     * 修改密码
     *
     * @param userId  当前登录用户ID
     * @param request 密码修改请求（原密码+新密码）
     */
    public void changePassword(String userId, PasswordChangeRequest request) {
        if (request.getOldPassword() == null || request.getOldPassword().isEmpty() ||
            request.getNewPassword() == null || request.getNewPassword().isEmpty()) {
            throw BusinessException.badRequest("请填写完整信息");
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.badRequest("用户不存在");
        }

        // 验证原密码（与原Express逻辑一致）
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw BusinessException.badRequest("原密码错误");
        }

        // 新密码长度校验
        if (request.getNewPassword().length() < 6) {
            throw BusinessException.badRequest("新密码长度不能少于6位");
        }

        // 更新密码（BCrypt加密）
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    /**
     * 忘记密码：凭邮箱验证码重置密码
     */
    public void resetPassword(ResetPasswordRequest request) {
        // 先校验验证码（通过后立即失效）
        emailCodeService.verifyCode(request.getEmail(), request.getCode());

        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, request.getEmail()));
        if (user == null) {
            throw BusinessException.notFound("该邮箱尚未注册");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        // 密码已改，清掉用户信息缓存
        cacheService.deleteCache("user:" + user.getId());
    }

    /**
     * 用户登出
     * 将AccessToken和RefreshToken同时加入黑名单，避免登出后凭RefreshToken无限续期
     *
     * @param accessToken  当前AccessToken
     * @param refreshToken 当前RefreshToken（可为空，兼容旧客户端）
     */
    public void logout(String accessToken, String refreshToken) {
        // 只拉黑到 token 自然过期为止，避免 Redis 里长期堆积无效 key
        if (accessToken != null && !accessToken.isEmpty()) {
            tokenBlacklistService.addToBlacklist(accessToken,
                    jwtUtil.getRemainingTtlMillis(accessToken, jwtUtil.getAccessTokenTtl()));
        }
        if (refreshToken != null && !refreshToken.isEmpty()) {
            tokenBlacklistService.addToBlacklist(refreshToken,
                    jwtUtil.getRemainingTtlMillis(refreshToken, jwtUtil.getRefreshTokenTtl()));
        }
    }

    /**
     * 刷新AccessToken
     * 使用RefreshToken换取新的AccessToken
     *
     * @param refreshToken RefreshToken
     * @return 新的 { token, user }
     */
    public Map<String, Object> refreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw BusinessException.unauthorized("刷新令牌不能为空");
        }

        // 已登出（纳入黑名单）的RefreshToken不可再用于续期
        if (tokenBlacklistService.isBlacklisted(refreshToken)) {
            throw BusinessException.unauthorized("刷新令牌已失效，请重新登录");
        }

        Claims claims;
        try {
            claims = jwtUtil.parseToken(refreshToken);
        } catch (JwtException e) {
            throw BusinessException.unauthorized("刷新令牌无效或已过期");
        }

        // 只能用RefreshToken续期，防止拿AccessToken冒充
        if (!jwtUtil.isRefreshToken(refreshToken)) {
            throw BusinessException.unauthorized("令牌类型无效");
        }

        String userId = claims.get("userId", String.class);
        String username = claims.get("username", String.class);

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.unauthorized("用户不存在");
        }

        String newAccessToken = jwtUtil.generateAccessToken(userId, username);

        Map<String, Object> result = new HashMap<>();
        result.put("token", newAccessToken);
        result.put("user", toUserVO(user));

        return result;
    }

    /**
     * 将User实体转为前端需要的VO（不含密码字段）
     */
    private Map<String, Object> toUserVO(User user) {
        Map<String, Object> vo = new HashMap<>();
        vo.put("id", user.getId());
        vo.put("username", user.getUsername());
        vo.put("nickname", user.getNickname());
        vo.put("avatar", user.getAvatar());
        vo.put("createdAt", user.getCreatedAt());
        vo.put("updatedAt", user.getUpdatedAt());
        return vo;
    }
}
