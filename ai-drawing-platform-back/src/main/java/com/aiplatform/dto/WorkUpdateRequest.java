package com.aiplatform.dto;

import java.math.BigDecimal;

/**
 * 更新作品请求参数
 * 对应 PUT /api/works/:id 请求体
 * 与原Express后端一致：所有字段均可选，仅更新传入的字段
 */
public class WorkUpdateRequest {

    private String title;
    private String imageUrl;
    private String prompt;
    private String negativePrompt;
    private String style;
    private Integer width;
    private Integer height;
    private Integer steps;
    private BigDecimal strength;
    private String model;
    private String status;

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
