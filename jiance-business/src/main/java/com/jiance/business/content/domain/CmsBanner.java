package com.jiance.business.content.domain;

import com.jiance.common.core.domain.BaseEntity;

/**
 * 首页轮播实体（对应 cms_banner）
 */
public class CmsBanner extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 ID */
    private Long id;

    /** 轮播主标题 */
    private String title;

    /** 副标题文案 */
    private String subtitle;

    /** 角标文案 */
    private String badgeText;

    /** 封面图片 URL */
    private String imageUrl;

    /** 样式主题标识 */
    private String themeStyle;

    /** 跳转类型 */
    private String jumpType;

    /** 目标 ID 或自定义小程序路径 */
    private String jumpTarget;

    /** 排序号（越小越靠前） */
    private Integer sortOrder;

    /** 状态（1启用 0停用） */
    private String status;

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

    private String invalidReason;
    public String getInvalidReason() { return invalidReason; }
    public void setInvalidReason(String invalidReason) { this.invalidReason = invalidReason; }

    private String targetLabel;
    public String getTargetLabel() { return targetLabel; }
    public void setTargetLabel(String targetLabel) { this.targetLabel = targetLabel; }

}
