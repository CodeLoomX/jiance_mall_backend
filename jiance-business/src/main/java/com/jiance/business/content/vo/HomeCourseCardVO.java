package com.jiance.business.content.vo;

import java.io.Serializable;

/**
 * 首页热门课程 / 搜索课程卡片 VO（只读聚合自 biz_course）
 */
public class HomeCourseCardVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private String shortTitle;
    private String category;
    /** 课程学费（单位：分） */
    private Integer priceFen;
    /** 展示用学费文案（元，保留两位小数，便于小程序直接渲染） */
    private String priceYuan;
    private String hoursDesc;
    private String classType;
    public String getClassType() { return classType; }
    public void setClassType(String classType) { this.classType = classType; }
    private String teachingMode;
    private String deliveryDesc;
    private String coverUrl;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String getShortTitle()
    {
        return shortTitle;
    }

    public void setShortTitle(String shortTitle)
    {
        this.shortTitle = shortTitle;
    }

    public String getCategory()
    {
        return category;
    }

    public void setCategory(String category)
    {
        this.category = category;
    }

    public Integer getPriceFen()
    {
        return priceFen;
    }

    public void setPriceFen(Integer priceFen)
    {
        this.priceFen = priceFen;
    }

    public String getPriceYuan()
    {
        return priceYuan;
    }

    public void setPriceYuan(String priceYuan)
    {
        this.priceYuan = priceYuan;
    }

    public String getHoursDesc()
    {
        return hoursDesc;
    }

    public void setHoursDesc(String hoursDesc)
    {
        this.hoursDesc = hoursDesc;
    }

    public String getTeachingMode() { return teachingMode; }
    public void setTeachingMode(String teachingMode) { this.teachingMode = teachingMode; }

    public String getDeliveryDesc()
    {
        return deliveryDesc;
    }

    public void setDeliveryDesc(String deliveryDesc)
    {
        this.deliveryDesc = deliveryDesc;
    }

    public String getCoverUrl()
    {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl)
    {
        this.coverUrl = coverUrl;
    }

    private String categoryName;
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    private String categoryIcon;
    public String getCategoryIcon() { return categoryIcon; }
    public void setCategoryIcon(String categoryIcon) { this.categoryIcon = categoryIcon; }


    private Boolean onlinePayEnabled;
    public Boolean getOnlinePayEnabled() { return onlinePayEnabled; }
    public void setOnlinePayEnabled(Boolean value) { onlinePayEnabled = value; }

    private Integer saleVersion;
    public Integer getSaleVersion() { return saleVersion; }
    public void setSaleVersion(Integer value) { saleVersion = value; }
}
