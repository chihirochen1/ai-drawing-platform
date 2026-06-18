package com.aiplatform.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 批量删除请求参数
 * 对应 POST /api/works/batch-delete 请求体
 */
public class BatchDeleteRequest {

    /** 要删除的作品ID列表 */
    @NotEmpty(message = "请选择要删除的作品")
    private List<String> ids;

    public List<String> getIds() { return ids; }
    public void setIds(List<String> ids) { this.ids = ids; }
}
