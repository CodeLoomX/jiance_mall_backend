package com.jiance.business.content.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 轮播图新增/编辑请求参数
 */
public class BannerSaveDTO
{
    /** 主键 ID（编辑时必传） */
    private Long id;

    /** 轮播主标题 */
    @NotBlank(message = "轮播主标题不能为空")
    @Size(max = 100, message = "轮播主标题不能超过100个字符")
    private String title;

    /** 副标题文案 */
    @Size(max = 200, message = "副标题不能超过200个字符")
    private String subtitle;

    /** 角标文案 */
    @Size(max = 60, message = "角标文案不能超过60个字符")
    private String badgeText;

    /** 封面图片 URL */
    @NotBlank(message = "封面图片不能为空")
    @Size(max = 500, message = "封面图片地址不能超过500个字符")
    private String imageUrl;

    /** 样式主题标识 */
    @Size(max = 30, message = "样式主题不能超过30个字符")
    private String themeStyle;

    /** 跳转类型 */
    @NotBlank(message = "跳转类型不能为空")
    @Size(max = 30, message = "跳转类型不能超过30个字符")
    private String jumpType;

    /** 目标 ID 或自定义小程序路径 */
    @Size(max = 255, message = "跳转目标不能超过255个字符")
    private String jumpTarget;

    /** 排序号（越小越靠前） */
    @Min(value = 0, message = "排序号不能小于0")
    private Integer sortOrder;

    /** 状态（1启用 0停用） */
    private String status;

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
}
