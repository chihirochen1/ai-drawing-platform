package com.aiplatform.mapper;

import com.aiplatform.entity.Work;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 作品数据访问层
 */
@Mapper
public interface WorkMapper extends BaseMapper<Work> {
    // BaseMapper已提供: insert, deleteById, updateById, selectById, selectList, selectPage 等

    /** 浏览量原子自增，避免读-改-写丢失更新 */
    @Update("UPDATE t_work SET views = IFNULL(views, 0) + 1 WHERE id = #{workId}")
    int incrementViews(@Param("workId") String workId);

    /** 点赞数原子增减，GREATEST 保证不为负 */
    @Update("UPDATE t_work SET likes = GREATEST(0, IFNULL(likes, 0) + #{delta}) WHERE id = #{workId}")
    int incrementLikes(@Param("workId") String workId, @Param("delta") int delta);
}
