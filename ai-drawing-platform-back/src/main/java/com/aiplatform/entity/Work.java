package com.aiplatform.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 作品实体类
 * 对应数据库表 t_work，存储AI生成的绘画作品信息
 */
@Data
@TableName("t_work")
public class Work {

    /** 作品ID（UUID格式） */
    @TableId
    private String id;

    /** 作者用户ID */
    @TableField("user_id")
    private String userId;

    /** 作品标题 */
    private String title;

    /** 图片URL（OSS自有存储或外部链接） */
    @TableField("image_url")
    private String imageUrl;

    /** AI生成使用的正向提示词 */
    private String prompt;

    /** AI生成使用的反向提示词 */
    @TableField("negative_prompt")
    private String negativePrompt;

    /** 绘画风格：二次元/写实/国风/科幻/插画/像素风/水彩/油画 */
    private String style;

    /** 图片宽度（像素） */
    private Integer width;

    /** 图片高度（像素） */
    private Integer height;

    /** AI生成步数 */
    private Integer steps;

    /** AI绘画强度（0.10~1.00） */
    private BigDecimal strength;

    /** 使用的AI模型名称 */
    private String model;

    /** 作品状态：draft(草稿)/published(已发布) */
    private String status;

    /** 点赞数 */
    private Integer likes;

    /** 浏览数 */
    private Integer views;

    /** 创建时间 */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /** 最后更新时间 */
    @TableField("updated_at")
    private LocalDateTime updatedAt;

    // ===== 以下为虚拟字段（API响应时动态注入，不存数据库） =====

    /** 作者昵称（关联查询注入） */
    @TableField(exist = false)
    private String authorNickname;

    /** 作者头像（关联查询注入） */
    @TableField(exist = false)
    private String authorAvatar;

    /** 当前用户是否已点赞（关联查询注入） */
    @TableField(exist = false)
    private Boolean isLiked;
}
