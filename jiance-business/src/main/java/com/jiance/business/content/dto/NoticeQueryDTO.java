package com.jiance.business.content.dto;

/**
 * 公告管理端分页查询参数
 */
public class NoticeQueryDTO
{
    /** 公告标题（模糊查询） */
    private String title;

    /** 公告分类（class_open / academy_news / platform） */
    private String category;

    /** 状态（0草稿/已撤回 1已发布） */
    private String status;

    /** 是否置顶（1是 0否） */
    private Integer isTop;

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public String getCategory()
    {
        return category;
    }

    public void setCategory(String category)
    {
        this.category = category;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public Integer getIsTop()
    {
        return isTop;
    }

    public void setIsTop(Integer isTop)
    {
        this.isTop = isTop;
    }

    private String phase;
    public String getPhase() { return phase; }
    public void setPhase(String phase) { this.phase = phase; }

}
