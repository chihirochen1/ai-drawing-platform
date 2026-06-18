package com.aiplatform.mapper;

import com.aiplatform.entity.UserSettings;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户AI设置数据访问层
 */
@Mapper
public interface UserSettingsMapper extends BaseMapper<UserSettings> {
}
