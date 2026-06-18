package com.aiplatform.mapper;

import com.aiplatform.entity.Work;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 作品数据访问层
 */
@Mapper
public interface WorkMapper extends BaseMapper<Work> {
    // BaseMapper已提供: insert, deleteById, updateById, selectById, selectList, selectPage 等
}
