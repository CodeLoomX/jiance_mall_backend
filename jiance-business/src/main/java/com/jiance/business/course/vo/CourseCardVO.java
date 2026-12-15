package com.jiance.business.course.vo;

import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 小程序端认证课程列表卡片 VO
 */
public class CourseCardVO
{
    private Long id;
    private String name;
    private String shortTitle;
    private String category;
    private Integer priceFen;
    private String hoursDesc;
    private String audience;
    private String deliveryDesc;
    private String coverUrl;
    private String intro;
    private Integer isHomeRecommend;

    /** 优先显示最近可报日期。仅有日期的待确认班期也展示，是否可报以 canEnroll 为准。 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate nearestStartDate;

    /** 与 nearestStartDate 对应的班期名称 */
    private String nearestScheduleName;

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

    public LocalDate getNearestStartDate()
    {
        return nearestStartDate;
    }

    public void setNearestStartDate(LocalDate nearestStartDate)
    {
        this.nearestStartDate = nearestStartDate;
    }

    public String getNearestScheduleName()
    {
        return nearestScheduleName;
    }

    public void setNearestScheduleName(String nearestScheduleName)
    {
        this.nearestScheduleName = nearestScheduleName;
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
    public String getCategoryIcon() { return categoryIcon; }
    public void setCategoryIcon(String categoryIcon) { this.categoryIcon = categoryIcon; }

    private Boolean canEnroll;
    public Boolean getCanEnroll() { return canEnroll; }
    public void setCanEnroll(Boolean canEnroll) { this.canEnroll = canEnroll; }

    private String unavailableReason;
    public String getUnavailableReason() { return unavailableReason; }
    public void setUnavailableReason(String unavailableReason) { this.unavailableReason = unavailableReason; }

    private Integer remainingCount;
    public Integer getRemainingCount() { return remainingCount; }
    public void setRemainingCount(Integer remainingCount) { this.remainingCount = remainingCount; }

    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private java.time.LocalDateTime nearestDeadline;
    public java.time.LocalDateTime getNearestDeadline() { return nearestDeadline; }
    public void setNearestDeadline(java.time.LocalDateTime nearestDeadline) { this.nearestDeadline = nearestDeadline; }


    private Boolean onlinePayEnabled;
    public Boolean getOnlinePayEnabled() { return onlinePayEnabled; }
    public void setOnlinePayEnabled(Boolean value) { onlinePayEnabled = value; }

    private Integer saleVersion;
    public Integer getSaleVersion() { return saleVersion; }
    public void setSaleVersion(Integer value) { saleVersion = value; }
}
