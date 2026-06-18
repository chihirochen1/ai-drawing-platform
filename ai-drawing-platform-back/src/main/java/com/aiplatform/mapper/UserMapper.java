package com.aiplatform.mapper;

import com.aiplatform.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户数据访问层
 * 继承MyBatis-Plus BaseMapper，自动获得CRUD方法
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
    // BaseMapper已提供: insert, deleteById, updateById, selectById, selectList, selectPage 等
    // 如有复杂查询，在此添加自定义方法
}
