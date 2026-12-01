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
        System.out.println("============================================");
        System.out.println("  AI绘图平台后端已启动 (SpringBoot 3.2)");
        System.out.println("  端口: " + port);
        System.out.println("  接口文档: http://localhost:" + port + "/api/works");
        System.out.println("============================================");
    }
}
