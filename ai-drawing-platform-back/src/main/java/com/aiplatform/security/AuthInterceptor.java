package com.aiplatform.security;

import com.aiplatform.annotation.NoAuth;
import com.aiplatform.common.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JWT认证拦截器
 * 拦截所有API请求，验证Authorization头中的AccessToken有效性
 * 与原有Express authMiddleware功能一致，但使用标准JWT替代base64令牌
 *
 * 公共接口（@NoAuth标记）跳过校验：
 * - POST /api/auth/login
 * - POST /api/auth/register
 * - GET  /api/works（作品列表）
 * - GET  /api/works/:id（作品详情）
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuthInterceptor.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TokenBlacklistService tokenBlacklistService;

    /**
     * 线程本地存储：当前请求的用户信息
     * Controller和Service可通过 AuthContext.getCurrentUser() 获取
     */
    private static final ThreadLocal<Map<String, Object>> currentUserHolder = new ThreadLocal<>();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 非Controller方法跳过（如静态资源请求）
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        HandlerMethod handlerMethod = (HandlerMethod) handler;

        // 检查是否有 @NoAuth 注解（标记为公共接口）
        boolean isPublic = handlerMethod.hasMethodAnnotation(NoAuth.class) ||
                handlerMethod.getBeanType().isAnnotationPresent(NoAuth.class);

        // 提取并验证Token
        String authHeader = request.getHeader("Authorization");
        String token = JwtUtil.extractToken(authHeader);

        if (isPublic) {
            // 公开接口：无 token 也放行；但带 token 时尝试解析，
            // 让 Service 层能识别当前用户（如作品列表区分"看自己草稿"与"看广场"）。
            // 解析失败不阻断请求——公开接口本就允许匿名访问。
            if (token != null && !tokenBlacklistService.isBlacklisted(token)) {
                try {
                    var claims = jwtUtil.parseToken(token);
                    if ("access".equals(claims.get("type", String.class))) {
                        Map<String, Object> userInfo = new ConcurrentHashMap<>();
                        userInfo.put("userId", claims.get("userId", String.class));
                        userInfo.put("username", claims.get("username", String.class));
                        userInfo.put("token", token);
                        currentUserHolder.set(userInfo);
                    }
                } catch (Exception ignored) {
                    // 公开接口对无效 token 保持匿名放行
                }
            }
            return true;
        }

        if (token == null) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            Map<String, Object> error = Map.of(
                "code", 401,
                "message", "未登录，请先登录"
            );
            response.getWriter().write(objectMapper.writeValueAsString(error));
            return false;
        }

        // 检查Token是否在黑名单中（已登出）
        if (tokenBlacklistService.isBlacklisted(token)) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            Map<String, Object> error = Map.of(
                "code", 401,
                "message", "token已失效，请重新登录"
            );
            response.getWriter().write(objectMapper.writeValueAsString(error));
            return false;
        }

        try {
            // 解析JWT令牌
            var claims = jwtUtil.parseToken(token);

            // 验证令牌类型必须是access（不能用refresh token访问接口）
            String tokenType = claims.get("type", String.class);
            if (!"access".equals(tokenType)) {
                response.setStatus(401);
                response.setContentType("application/json;charset=UTF-8");
                Map<String, Object> error = Map.of(
                    "code", 401,
                    "message", "请使用访问令牌"
                );
                response.getWriter().write(objectMapper.writeValueAsString(error));
                return false;
            }

            // 将用户信息存入ThreadLocal，供后续使用
            Map<String, Object> userInfo = new ConcurrentHashMap<>();
            userInfo.put("userId", claims.get("userId", String.class));
            userInfo.put("username", claims.get("username", String.class));
            userInfo.put("token", token);
            currentUserHolder.set(userInfo);

            return true;
        } catch (Exception e) {
            log.warn("Token验证失败: {}", e.getMessage());
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            Map<String, Object> error = Map.of(
                "code", 401,
                "message", "token无效或已过期"
            );
            response.getWriter().write(objectMapper.writeValueAsString(error));
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                 Object handler, Exception ex) {
        // 清理ThreadLocal，避免内存泄漏
        currentUserHolder.remove();
    }

    /**
     * 获取当前登录用户的ID
     */
    public static String getCurrentUserId() {
        Map<String, Object> userInfo = currentUserHolder.get();
        if (userInfo == null) return null;
        return (String) userInfo.get("userId");
    }

    /**
     * 获取当前登录用户的Token
     */
    public static String getCurrentToken() {
        Map<String, Object> userInfo = currentUserHolder.get();
        if (userInfo == null) return null;
        return (String) userInfo.get("token");
    }
}
