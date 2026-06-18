package com.aiplatform.dto;

/**
 * 用户个人资料更新请求参数
 * 对应 PUT /api/user/profile 请求体
 */
public class ProfileUpdateRequest {

    /** 昵称（可选，传入则更新） */
    private String nickname;

    /** 头像（可选，Base64 Data URI） */
    private String avatar;

    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }

    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
}
