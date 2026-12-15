package com.jiance.business.course.domain;

import com.jiance.common.core.domain.BaseEntity;

/**
 * 认证课程表 biz_course
 */
public class BizCourse extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 ID */
    private Long id;

    /** 课程名称 */
    private String name;

    /** 首页短标题 */
    private String shortTitle;

    /** 体系分类（H3C / RedHat） */
    private String category;

    /** 课程学费（分） */
    private Integer priceFen;

    /** 课时安排（如：40课时（5天）） */
    private String hoursDesc;

    /** 适合人群 */
    private String audience;

    /** 班型补充说明 */
    private String deliveryDesc;

    /** 课程封面图 URL */
    private String coverUrl;

    /** 课程简介 */
    private String intro;

    /** 是否首页热门展示（1是 0否） */
    private Integer isHomeRecommend;

    /** 排序号（越小越靠前） */
    private Integer sortOrder;

    /** 上下架状态（1上架 0下架） */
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

    public String getHoursDesc()
    {
        return hoursDesc;
    }

    public void setHoursDesc(String hoursDesc)
    {
        this.hoursDesc = hoursDesc;
    }

    public String getAudience()
    {
        return audience;
    }

    public void setAudience(String audience)
    {
        this.audience = audience;
    }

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

    public String getIntro()
    {
        return intro;
    }

    public void setIntro(String intro)
    {
        this.intro = intro;
    }

    public Integer getIsHomeRecommend()
    {
        return isHomeRecommend;
    }

    public void setIsHomeRecommend(Integer isHomeRecommend)
    {
        this.isHomeRecommend = isHomeRecommend;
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

    private Integer totalHours;
    public Integer getTotalHours() { return totalHours; }
    public void setTotalHours(Integer totalHours) { this.totalHours = totalHours; }

    private Integer trainingDays;
    public Integer getTrainingDays() { return trainingDays; }
    public void setTrainingDays(Integer trainingDays) { this.trainingDays = trainingDays; }

    private String teachingMode;
    public String getTeachingMode() { return teachingMode; }
    public void setTeachingMode(String teachingMode) { this.teachingMode = teachingMode; }

    private String classType;
    public String getClassType() { return classType; }
    public void setClassType(String classType) { this.classType = classType; }

    private String categoryName;
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    private String categoryIcon;
    private Integer scheduleCount;
    public Integer getScheduleCount() { return scheduleCount; }
    public void setScheduleCount(Integer scheduleCount) { this.scheduleCount = scheduleCount; }

    public String getCategoryIcon() { return categoryIcon; }
    public void setCategoryIcon(String categoryIcon) { this.categoryIcon = categoryIcon; }


    private Boolean onlinePayEnabled;
    public Boolean getOnlinePayEnabled() { return onlinePayEnabled; }
    public void setOnlinePayEnabled(Boolean value) { onlinePayEnabled = value; }

    private Integer saleVersion;
    public Integer getSaleVersion() { return saleVersion; }
    public void setSaleVersion(Integer value) { saleVersion = value; }

    private Integer version;
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { version = value; }
}
