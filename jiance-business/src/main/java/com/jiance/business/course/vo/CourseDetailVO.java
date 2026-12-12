package com.jiance.business.course.vo;

import java.util.Collections;
import java.util.List;

/**
 * 小程序端认证课程详情 VO（含关联班期列表）
 */
public class CourseDetailVO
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
    private List<CourseScheduleVO> schedules = Collections.emptyList();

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

    public List<CourseScheduleVO> getSchedules()
    {
        return schedules;
    }

    public void setSchedules(List<CourseScheduleVO> schedules)
    {
        this.schedules = schedules;
    }
}
