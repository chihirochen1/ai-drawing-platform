package com.aiplatform.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 风格模板实体类
 * 对应数据库表 t_style_template
 * 主键为复合主键: (id, user_id)
 */
@Data
@TableName("t_style_template")
public class StyleTemplate {

    /** 模板ID（tpl001等或时间戳字符串） */
    private String id;

    /** 所属用户ID */
    @TableField("user_id")
    private String userId;

    /** 模板名称 */
    private String name;

    /** 正向提示词模板 */
    private String prompt;

    /** 反向提示词模板 */
    @TableField("negative_prompt")
    private String negativePrompt;

    /** 关联的绘画风格 */
    private String style;
}
