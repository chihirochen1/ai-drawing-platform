package com.aiplatform.dto;

import java.math.BigDecimal;

/**
 * AI设置保存请求参数
 * 对应 PUT /api/settings 请求体
 */
public class SettingsSaveRequest {

    private String apiUrl;
    private String apiKey;          // 可能包含"***"占位符
    private Integer defaultWidth;
    private Integer defaultHeight;
    private Integer defaultSteps;
    private BigDecimal defaultStrength;
    private String defaultModel;
    private String imageFormat;
    private Boolean cacheEnabled;

    public String getApiUrl() { return apiUrl; }
    public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public Integer getDefaultWidth() { return defaultWidth; }
    public void setDefaultWidth(Integer defaultWidth) { this.defaultWidth = defaultWidth; }

    public Integer getDefaultHeight() { return defaultHeight; }
    public void setDefaultHeight(Integer defaultHeight) { this.defaultHeight = defaultHeight; }

    public Integer getDefaultSteps() { return defaultSteps; }
    public void setDefaultSteps(Integer defaultSteps) { this.defaultSteps = defaultSteps; }

    public BigDecimal getDefaultStrength() { return defaultStrength; }
    public void setDefaultStrength(BigDecimal defaultStrength) { this.defaultStrength = defaultStrength; }

    public String getDefaultModel() { return defaultModel; }
    public void setDefaultModel(String defaultModel) { this.defaultModel = defaultModel; }

    public String getImageFormat() { return imageFormat; }
    public void setImageFormat(String imageFormat) { this.imageFormat = imageFormat; }

    public Boolean getCacheEnabled() { return cacheEnabled; }
    public void setCacheEnabled(Boolean cacheEnabled) { this.cacheEnabled = cacheEnabled; }
}
