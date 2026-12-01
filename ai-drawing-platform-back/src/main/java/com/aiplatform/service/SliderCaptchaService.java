package com.aiplatform.service;

import com.aiplatform.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.util.*;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 轻量滑块拼图验证码
 *
 * 后端生成带缺口的背景图与滑块图，缺口位置存 Redis；
 * 校验时除了比对拖动距离，还分析轨迹特征（抖动、变速、时长），
 * 拒绝脚本常见的"匀速直线拖动"。
 */
@Service
public class SliderCaptchaService {

    private static final Logger log = LoggerFactory.getLogger(SliderCaptchaService.class);

    private static final String PREFIX = "captcha:slider:";
    private static final long TTL_SECONDS = 300;
    private static final int IMG_W = 300;
    private static final int IMG_H = 150;
    private static final int BLOCK = 42;          // 滑块边长
    private static final int X_MIN = 60;          // 缺口最小 x（留出边距）
    private static final int X_MAX = IMG_W - BLOCK - 20;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private final SecureRandom random = new SecureRandom();

    /**
     * 生成滑块挑战
     *
     * @return token / bgImage / sliderImage / sliderY
     */
    public Map<String, Object> generate() {
        int targetX = X_MIN + random.nextInt(X_MAX - X_MIN);
        int blockY = 40 + random.nextInt(IMG_H - BLOCK - 60);

        BufferedImage bg = createBackground(targetX, blockY);
        BufferedImage slider = createSlider(bg, targetX, blockY);

        String token = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(PREFIX + token, String.valueOf(targetX), TTL_SECONDS, TimeUnit.SECONDS);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("bgImage", toDataUri(bg));
        result.put("sliderImage", toDataUri(slider));
        result.put("sliderY", blockY);
        return result;
    }

    /**
     * 校验滑块
     *
     * @param token 挑战 token
     * @param trail 轨迹点，每个元素为 [x, y, t]，x 为滑块位移，y 为鼠标相对纵坐标，t 为毫秒时间戳
     */
    public void verify(String token, List<List<Double>> trail) {
        if (token == null || token.isEmpty()) {
            throw BusinessException.badRequest("请先完成滑块验证");
        }
        String key = PREFIX + token;
        String stored = redisTemplate.opsForValue().get(key);
        if (stored == null) {
            throw BusinessException.badRequest("验证已过期，请重试");
        }
        // 一次性：无论校验成败都删除，防止重放
        redisTemplate.delete(key);

        int targetX;
        try {
            targetX = Integer.parseInt(stored);
        } catch (NumberFormatException e) {
            throw BusinessException.badRequest("验证数据异常，请重试");
        }

        if (trail == null || trail.size() < 6) {
            throw BusinessException.badRequest("请拖动滑块完成验证");
        }

        // 取最后一个点的 x 作为最终位移
        double finalX = trail.get(trail.size() - 1).get(0);
        if (Math.abs(finalX - targetX) > 8) {
            throw BusinessException.badRequest("滑块未对齐，请重试");
        }

        analyzeTrail(trail);
    }

    /**
     * 轨迹特征分析：识别脚本的匀速直线运动
     */
    private void analyzeTrail(List<List<Double>> trail) {
        long startTime = trail.get(0).get(2).longValue();
        long endTime = trail.get(trail.size() - 1).get(2).longValue();
        long duration = endTime - startTime;
        if (duration < 300) {
            throw BusinessException.badRequest("拖动过快，请重试");
        }
        if (duration > 60000) {
            throw BusinessException.badRequest("拖动超时，请重试");
        }

        // 1) 纵坐标抖动：真人拖动会有上下微抖，脚本通常是完全水平的一条直线
        double yMin = Double.MAX_VALUE;
        double yMax = -Double.MAX_VALUE;
        for (List<Double> p : trail) {
            double y = p.get(1);
            yMin = Math.min(yMin, y);
            yMax = Math.max(yMax, y);
        }
        if (yMax - yMin < 1.5) {
            throw BusinessException.badRequest("未检测到人工操作轨迹");
        }

        // 2) 速度波动：真人拖动速度时快时慢，脚本匀速
        int speedChanges = 0;
        double prevSpeed = -1;
        for (int i = 1; i < trail.size(); i++) {
            double dx = trail.get(i).get(0) - trail.get(i - 1).get(0);
            double dt = trail.get(i).get(2) - trail.get(i - 1).get(2);
            if (dt <= 0) continue;
            double speed = dx / dt;
            if (prevSpeed >= 0 && Math.abs(speed - prevSpeed) > 0.02) {
                speedChanges++;
            }
            prevSpeed = speed;
        }
        if (speedChanges < 3) {
            throw BusinessException.badRequest("拖动轨迹异常，请重试");
        }
    }

    /**
     * 生成背景图：渐变 + 装饰图形 + 缺口
     */
    private BufferedImage createBackground(int gapX, int gapY) {
        BufferedImage img = new BufferedImage(IMG_W, IMG_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 渐变底
        Color c1 = new Color(120 + random.nextInt(80), 140 + random.nextInt(80), 200 + random.nextInt(50));
        Color c2 = new Color(60 + random.nextInt(80), 100 + random.nextInt(80), 180 + random.nextInt(60));
        g.setPaint(new GradientPaint(0, 0, c1, IMG_W, IMG_H, c2));
        g.fillRect(0, 0, IMG_W, IMG_H);

        // 随机圆点/线条作为纹理，帮助肉眼定位缺口
        for (int i = 0; i < 18; i++) {
            g.setColor(new Color(random.nextInt(255), random.nextInt(255), random.nextInt(255), 90));
            if (random.nextBoolean()) {
                g.fillOval(random.nextInt(IMG_W), random.nextInt(IMG_H), 8 + random.nextInt(22), 8 + random.nextInt(22));
            } else {
                g.drawLine(random.nextInt(IMG_W), random.nextInt(IMG_H),
                        random.nextInt(IMG_W), random.nextInt(IMG_H));
            }
        }

        // 缺口：深色半透明方块 + 白色描边
        g.setColor(new Color(0, 0, 0, 140));
        g.fillRect(gapX, gapY, BLOCK, BLOCK);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.drawRect(gapX, gapY, BLOCK, BLOCK);
        g.dispose();
        return img;
    }

    /**
     * 从背景图裁出滑块图
     */
    private BufferedImage createSlider(BufferedImage bg, int gapX, int gapY) {
        BufferedImage slider = new BufferedImage(BLOCK, BLOCK, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = slider.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 裁出缺口区域的内容
        g.drawImage(bg.getSubimage(gapX, gapY, BLOCK, BLOCK), 0, 0, null);
        // 滑块描边
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f));
        g.drawRect(0, 0, BLOCK - 1, BLOCK - 1);
        g.dispose();
        return slider;
    }

    private String toDataUri(BufferedImage img) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (Exception e) {
            log.error("滑块图片生成失败", e);
            throw BusinessException.badRequest("验证码生成失败");
        }
    }
}
