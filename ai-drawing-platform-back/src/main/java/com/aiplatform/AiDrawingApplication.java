package com.aiplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * AI绘图平台 - SpringBoot3主启动类
 *
 * 启动顺序要求：
 * 1. MySQL数据库已启动并执行项目根目录下的 sql/ai_drawing_platform.sql
 * 2. Redis服务已启动（默认端口6379）
 * 3. OSS配置已填写（application-dev.yml）
 * 4. 启动本应用: mvn spring-boot:run
 *
 * @EnableAsync 开启异步任务支持（AI图片生成使用异步处理）
 */
@SpringBootApplication
@EnableAsync
public class AiDrawingApplication {

    public static void main(String[] args) {
        var ctx = SpringApplication.run(AiDrawingApplication.class, args);
        String port = ctx.getEnvironment().getProperty("server.port", "8081");
        String[] profiles = ctx.getEnvironment().getActiveProfiles();
        boolean isDev = profiles.length == 0 || "dev".equals(profiles[0]);

        System.out.println("============================================");
        System.out.println("  AI绘图平台后端已启动");
        System.out.println("  端口: " + port);
        System.out.println("  当前配置: " + (profiles.length > 0 ? String.join(",", profiles) : "default"));
        System.out.println("  接口文档: http://localhost:" + port + "/api/works");
        System.out.println("============================================");

        // 生产环境若忘记切 profile，用醒目标志提醒，避免带着 dev 的空密码/DEBUG 日志上线
        boolean looksLikeProd = System.getenv("JWT_SECRET") != null
                || System.getenv("MYSQL_PASSWORD") != null
                || System.getenv("OSS_ACCESS_KEY_ID") != null;
        if (isDev && looksLikeProd) {
            System.err.println("!! 警告：检测到生产环境变量但当前仍是 dev 配置！");
            System.err.println("!! 请设置 SPRING_PROFILES_ACTIVE=prod 后重启，否则会使用开发环境的空密码与调试日志。");
        }
    }
}
