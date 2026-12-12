package com.jiance.business.content.dto;

/**
 * 轮播图管理端分页查询参数
 */
public class BannerQueryDTO
{
    /** 轮播主标题（模糊查询） */
    private String title;

    /** 跳转类型 */
    private String jumpType;

    /** 状态（1启用 0停用） */
    private String status;

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public String getJumpType()
    {
        return jumpType;
    }

    public void setJumpType(String jumpType)
    {
        this.jumpType = jumpType;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }
}
