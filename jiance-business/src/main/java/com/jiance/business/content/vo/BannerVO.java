package com.jiance.business.content.vo;

import java.io.Serializable;

/**
 * 轮播图展示 VO（供小程序首页使用）
 */
public class BannerVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String title;
    private String subtitle;
    private String badgeText;
    private String imageUrl;
    private String themeStyle;
    private String jumpType;
    private String jumpTarget;
    private Integer sortOrder;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public String getSubtitle()
    {
        return subtitle;
    }

    public void setSubtitle(String subtitle)
    {
        this.subtitle = subtitle;
    }

    public String getBadgeText()
    {
        return badgeText;
    }

    public void setBadgeText(String badgeText)
    {
        this.badgeText = badgeText;
    }

    public String getImageUrl()
    {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl)
    {
        this.imageUrl = imageUrl;
    }

    public String getThemeStyle()
    {
        return themeStyle;
    }

    public void setThemeStyle(String themeStyle)
    {
        this.themeStyle = themeStyle;
    }

    public String getJumpType()
    {
        return jumpType;
    }

    public void setJumpType(String jumpType)
    {
        this.jumpType = jumpType;
    }

    public String getJumpTarget()
    {
        return jumpTarget;
    }

    public void setJumpTarget(String jumpTarget)
    {
        this.jumpTarget = jumpTarget;
    }

    public Integer getSortOrder()
    {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder)
    {
        this.sortOrder = sortOrder;
    }
}
