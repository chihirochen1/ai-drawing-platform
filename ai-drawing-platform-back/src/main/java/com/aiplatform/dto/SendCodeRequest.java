package com.aiplatform.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 发送邮箱验证码请求（需先通过滑块验证）
 */
public class SendCodeRequest {

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    @NotBlank(message = "缺少滑块验证令牌")
    private String captchaToken;

    /** 轨迹点，每点 [x, y, t] */
    @NotNull(message = "缺少滑块轨迹")
    private List<List<Double>> trail;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getCaptchaToken() { return captchaToken; }
    public void setCaptchaToken(String captchaToken) { this.captchaToken = captchaToken; }

    public List<List<Double>> getTrail() { return trail; }
    public void setTrail(List<List<Double>> trail) { this.trail = trail; }
}
