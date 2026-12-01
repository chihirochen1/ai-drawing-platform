package com.aiplatform.service;

import com.aiplatform.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.concurrent.TimeUnit;

/**
 * 邮箱验证码服务
 *
 * 验证码存 Redis，5 分钟有效；同一邮箱 60 秒内不能重复发送。
 * 未配置 MAIL_USERNAME 时（本地开发），验证码只打印到日志，不真实发信。
 */
@Service
public class EmailCodeService {

    private static final Logger log = LoggerFactory.getLogger(EmailCodeService.class);
    private static final String CODE_PREFIX = "email:code:";
    private static final String SEND_INTERVAL_PREFIX = "email:sent:";
    private static final long CODE_TTL_MINUTES = 5;
    private static final long SEND_INTERVAL_SECONDS = 60;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    private final SecureRandom random = new SecureRandom();

    /**
     * 发送验证码
     */
    public void sendCode(String email) {
        if (email == null || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw BusinessException.badRequest("邮箱格式不正确");
        }

        String intervalKey = SEND_INTERVAL_PREFIX + email;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(intervalKey))) {
            throw BusinessException.badRequest("发送过于频繁，请 60 秒后重试");
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        redisTemplate.opsForValue().set(CODE_PREFIX + email, code, CODE_TTL_MINUTES, TimeUnit.MINUTES);
        redisTemplate.opsForValue().set(intervalKey, "1", SEND_INTERVAL_SECONDS, TimeUnit.SECONDS);

        if (mailSender == null || mailUsername == null || mailUsername.isEmpty()) {
            // 本地开发未配置邮件服务：打印到日志便于测试
            log.warn("【开发模式】邮箱 {} 的验证码是: {}（未配置 MAIL_USERNAME，未真实发送）", email, code);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailUsername);
            message.setTo(email);
            message.setSubject("AI绘图平台 - 注册验证码");
            message.setText("您的注册验证码是：" + code + "\n验证码 " + CODE_TTL_MINUTES + " 分钟内有效，请勿转发给他人。");
            mailSender.send(message);
            log.info("注册验证码已发送至 {}", email);
        } catch (Exception e) {
            log.error("邮件发送失败: {}", email, e);
            throw BusinessException.badRequest("验证码发送失败，请稍后重试");
        }
    }

    /**
     * 校验验证码（校验通过后立即删除，防止重复使用）
     */
    public void verifyCode(String email, String code) {
        if (email == null || code == null || code.isEmpty()) {
            throw BusinessException.badRequest("邮箱或验证码不能为空");
        }
        String key = CODE_PREFIX + email;
        String cached = redisTemplate.opsForValue().get(key);
        if (cached == null) {
            throw BusinessException.badRequest("验证码已过期，请重新发送");
        }
        if (!cached.equals(code.trim())) {
            throw BusinessException.badRequest("验证码错误");
        }
        redisTemplate.delete(key);
    }
}
