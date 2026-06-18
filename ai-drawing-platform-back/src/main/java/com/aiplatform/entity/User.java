package com.aiplatform.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体类
 * 对应数据库表 t_user，存储用户账号信息
 * 注意：password字段在JSON序列化时仅允许写入（反序列化），不允许读取（序列化）
 */
@Data
@TableName("t_user")
public class User {

    /** 用户ID（UUID格式，兼容原有数据格式如u001） */
    @TableId
    private String id;

    /** 登录用户名 */
    private String username;

    /**
     * 密码（BCrypt加密后的哈希值）
     * @JsonIgnore 序列化时忽略（API响应不包含密码）
     * @JsonProperty 反序列化时允许接收（注册/登录时需要）
     */
    @JsonIgnore
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    /** 昵称/显示名称 */
    private String nickname;

    /** 头像（Base64编码的Data URI） */
    private String avatar;

    /** 注册时间 */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /** 最后更新时间 */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
