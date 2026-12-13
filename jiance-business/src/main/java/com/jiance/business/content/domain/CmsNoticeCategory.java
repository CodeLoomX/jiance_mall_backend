package com.jiance.business.content.domain;

import com.jiance.common.core.domain.BaseEntity;

/**
 * 小程序公告分类实体（对应 cms_notice_category）
 */
public class CmsNoticeCategory extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 分类固定编码 */
    private String code;

    /** 分类名称 */
    private String name;

    /** 展示顺序（从 1 起连续递增） */
    private Integer sortOrder;

    /** 状态（1启用 0停用） */
    private String status;

    /** 逻辑删除标志（0正常 2删除） */
    private String delFlag;

    /** 关联有效/未删除公告数 */
    private Integer noticeCount;

    public String getCode()
    {
        return code;
    }

    public void setCode(String code)
    {
        this.code = code;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public Integer getSortOrder()
    {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder)
    {
        this.sortOrder = sortOrder;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }

    public Integer getNoticeCount()
    {
        return noticeCount;
    }

    public void setNoticeCount(Integer noticeCount)
    {
        this.noticeCount = noticeCount;
    }
}
