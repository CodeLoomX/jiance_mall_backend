package com.jiance.business.content.service;

import com.jiance.business.content.dto.IntroSaveDTO;
import com.jiance.business.content.vo.IntroVO;

/**
 * 企业简介与南京工匠学院介绍配置服务
 */
public interface ContentIntroService
{
    /** 按配置键查询介绍配置（双端共用） */
    IntroVO getIntroByKey(String configKey);

    /** 保存介绍配置（存在则更新，不存在则新增） */
    int saveIntro(String configKey, IntroSaveDTO dto, String operator);
}
