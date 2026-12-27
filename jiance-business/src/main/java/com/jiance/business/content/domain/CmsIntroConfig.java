package com.jiance.business.content.domain;

import com.jiance.common.core.domain.BaseEntity;

/**
 * 小程序内容配置实体（对应 cms_intro_config）
 */
public class CmsIntroConfig extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 ID */
    private Long id;

    /** 唯一键（company_profile / craftsman_academy / miniapp_tabbar / miniapp_customer_service） */
    private String configKey;

    /** 主名称 */
    private String title;

    /** 结构化配置 JSON 字符串 */
    private String contentJson;

    /** 逻辑删除标志（0正常 2删除） */
    private String delFlag;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getConfigKey()
    {
        return configKey;
    }

    public void setConfigKey(String configKey)
    {
        this.configKey = configKey;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public String getContentJson()
    {
        return contentJson;
    }

    public void setContentJson(String contentJson)
    {
        this.contentJson = contentJson;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }
}
