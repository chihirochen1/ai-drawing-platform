package com.aiplatform.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * AI图片生成请求参数
 * 对应 POST /api/works/generate 请求体
 */
public class GenerateRequest {

    /** 正向提示词（必填） */
    @NotBlank(message = "提示词不能为空")
    private String prompt;

    /** 反向提示词（可选） */
    private String negativePrompt;

    /** 绘画风格 */
    private String style;

    /** 图片宽度，默认512 */
    private Integer width;

    /** 图片高度，默认512 */
    private Integer height;

    /** 生成步数（GPT Image 2忽略） */
    private Integer steps;

    /** 绘画强度（GPT Image 2忽略） */
    private Double strength;

    /** AI模型名称，默认"gpt-image-2" */
    private String model;

    /** 参考图片（Base64编码），用于图生图二创，可选 */
    private String image;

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

    public Double getStrength() { return strength; }
    public void setStrength(Double strength) { this.strength = strength; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
}
