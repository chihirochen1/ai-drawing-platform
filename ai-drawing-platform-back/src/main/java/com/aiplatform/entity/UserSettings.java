package com.aiplatform.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户AI设置实体类
 * 对应数据库表 t_user_settings
 */
@Data
@TableName("t_user_settings")
public class UserSettings {

    /** 自增主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID（唯一） */
    @TableField("user_id")
    private String userId;

    /** AI API地址 */
    @TableField("api_url")
    private String apiUrl;

    /** AI API密钥（明文存储，读取时脱敏返回） */
    @TableField("api_key")
    private String apiKey;

    /** 默认生成图片宽度 */
    @TableField("default_width")
    private Integer defaultWidth;

    /** 默认生成图片高度 */
    @TableField("default_height")
    private Integer defaultHeight;

    /** 默认生成步数 */
    @TableField("default_steps")
    private Integer defaultSteps;

    /** 默认绘画强度 */
    @TableField("default_strength")
    private BigDecimal defaultStrength;

    /** 默认AI模型 */
    @TableField("default_model")
    private String defaultModel;

    /** 图片格式 */
    @TableField("image_format")
    private String imageFormat;

    /** 是否启用缓存：1启用/0禁用 */
    @TableField("cache_enabled")
    private Boolean cacheEnabled;

    /** 最后更新时间 */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
