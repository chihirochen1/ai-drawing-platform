package com.aiplatform.dto;

import java.math.BigDecimal;

/**
 * 创建/保存作品请求参数
 * 对应 POST /api/works 请求体
 * 所有字段可选，有默认值
 */
public class WorkCreateRequest {

    /** 作品标题，默认"未命名作品" */
    private String title;

    /** 图片URL */
    private String imageUrl;

    /** 正向提示词 */
    private String prompt;

    /** 反向提示词 */
    private String negativePrompt;

    /** 绘画风格，默认"插画" */
    private String style;

    /** 图片宽度，默认512 */
    private Integer width;

    /** 图片高度，默认512 */
    private Integer height;

    /** 生成步数，默认12 */
    private Integer steps;

    /** 绘画强度，默认0.50 */
    private BigDecimal strength;

    /** AI模型名称，默认"gpt-image-2" */
    private String model;

    /** 作品状态：draft(草稿)/published(已发布)，默认"draft" */
    private String status;

    // ===== Getters / Setters =====

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getPrompt() { return prompt; }
    public void setPrompt(String prompt) { this.prompt = prompt; }

    public String getNegativePrompt() { return negativePrompt; }
    public void setNegativePrompt(String negativePrompt) { this.negativePrompt = negativePrompt; }

    public String getStyle() { return style; }
    public void setStyle(String style) { this.style = style; }

    public Integer getWidth() { return width; }
    public void setWidth(Integer width) { this.width = width; }

    public Integer getHeight() { return height; }
    public void setHeight(Integer height) { this.height = height; }

    public Integer getSteps() { return steps; }
    public void setSteps(Integer steps) { this.steps = steps; }

    public BigDecimal getStrength() { return strength; }
    public void setStrength(BigDecimal strength) { this.strength = strength; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
