package com.aiplatform.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 风格模板请求参数
 * 对应 POST/PUT /api/settings/templates 请求体
 */
public class TemplateRequest {

    /** 模板名称（必填） */
    @NotBlank(message = "模板名称不能为空")
    private String name;

    /** 正向提示词（必填） */
    @NotBlank(message = "提示词不能为空")
    private String prompt;

    /** 反向提示词（可选） */
    private String negativePrompt;

    /** 绘画风格（可选） */
    private String style;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPrompt() { return prompt; }
    public void setPrompt(String prompt) { this.prompt = prompt; }

    public String getNegativePrompt() { return negativePrompt; }
    public void setNegativePrompt(String negativePrompt) { this.negativePrompt = negativePrompt; }

    public String getStyle() { return style; }
    public void setStyle(String style) { this.style = style; }
}
