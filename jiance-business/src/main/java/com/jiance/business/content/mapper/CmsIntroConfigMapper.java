package com.jiance.business.content.mapper;

import com.jiance.business.content.domain.CmsIntroConfig;

/**
 * 企业介绍、工匠学院介绍及小程序入口配置
 */
public interface CmsIntroConfigMapper
{
    /** 按唯一配置键查询 */
    CmsIntroConfig selectByConfigKey(String configKey);

    /** 新增介绍配置 */
    int insertIntroConfig(CmsIntroConfig config);

    /** 按唯一配置键更新介绍配置 */
    int updateIntroConfig(CmsIntroConfig config);

    /** 首次保存和后续修改按唯一配置键原子写入。 */
    void saveTabBar(CmsIntroConfig config);

    /** 微信客服入口使用独立配置键。 */
    void saveCustomerService(CmsIntroConfig config);
}
