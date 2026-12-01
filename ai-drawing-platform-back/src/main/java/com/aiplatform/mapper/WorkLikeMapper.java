package com.aiplatform.mapper;

import com.aiplatform.entity.WorkLike;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apache.ibatis.annotations.*;

/**
 * 点赞关联数据访问层
 * 注意：t_work_like 使用复合主键 (work_id, user_id)，MyBatis-Plus不支持复合主键的BaseMapper
 * 因此使用原生SQL注解方式操作
 */
@Mapper
public interface WorkLikeMapper {

    /** 查询点赞记录 */
    @Select("SELECT * FROM t_work_like WHERE work_id = #{workId} AND user_id = #{userId}")
    WorkLike selectOne(WorkLike entity);

    /** 插入点赞记录 */
    @Insert("INSERT INTO t_work_like (work_id, user_id, created_at) VALUES (#{workId}, #{userId}, #{createdAt})")
    int insert(WorkLike entity);

    /** 删除点赞记录 */
    @Delete("DELETE FROM t_work_like WHERE work_id = #{workId} AND user_id = #{userId}")
    int delete(WorkLike entity);

    /** 按作品ID删除所有关联点赞 */
    @Delete("DELETE FROM t_work_like WHERE work_id = #{workId}")
    int deleteByWorkId(@Param("workId") String workId);

    /** 按作品ID批量删除 */
    @Delete("<script>DELETE FROM t_work_like WHERE work_id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int deleteByWorkIds(@Param("ids") java.util.List<String> ids);

    /** 查询当前用户对指定作品集的点赞记录（批量，避免N+1） */
    @Select("<script>SELECT work_id FROM t_work_like WHERE user_id = #{userId} AND work_id IN "
            + "<foreach collection='workIds' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    java.util.List<String> selectLikedWorkIds(@Param("userId") String userId,
                                              @Param("workIds") java.util.List<String> workIds);
}
