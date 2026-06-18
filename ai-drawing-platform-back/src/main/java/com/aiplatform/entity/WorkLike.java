package com.aiplatform.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 点赞关联实体类
 * 对应数据库表 t_work_like，记录用户对作品的点赞关系
 */
@Data
@TableName("t_work_like")
public class WorkLike {

    /** 作品ID */
    @TableField("work_id")
    private String workId;

    /** 点赞用户ID */
    @TableField("user_id")
    private String userId;

    /** 点赞时间 */
    @TableField("created_at")
    private LocalDateTime createdAt;
}
