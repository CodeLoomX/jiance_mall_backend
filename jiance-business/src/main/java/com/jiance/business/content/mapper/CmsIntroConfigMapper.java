package com.jiance.business.content.mapper;

import com.jiance.business.content.domain.CmsIntroConfig;

/**
 * 企业与工匠学院介绍配置 Mapper
 */
public interface CmsIntroConfigMapper
{
    /** 按唯一配置键查询 */
    CmsIntroConfig selectByConfigKey(String configKey);

    /** 新增介绍配置 */
    int insertIntroConfig(CmsIntroConfig config);

    /** 按唯一配置键更新介绍配置 */
    int updateIntroConfig(CmsIntroConfig config);
}
