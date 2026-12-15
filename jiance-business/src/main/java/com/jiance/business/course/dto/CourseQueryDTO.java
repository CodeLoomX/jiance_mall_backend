package com.jiance.business.course.dto;

/**
 * 认证课程查询参数
 */
public class CourseQueryDTO
{
    /** 课程名称（模糊查询） */
    private String name;

    /** 体系分类（H3C / RedHat） */
    private String category;

    /** 上下架状态（1上架 0下架） */
    private String status;

    /** 是否首页热门展示（1是 0否） */
    private Integer isHomeRecommend;

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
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

    public Integer getIsHomeRecommend()
    {
        return isHomeRecommend;
    }

    public void setIsHomeRecommend(Integer isHomeRecommend)
    {
        this.isHomeRecommend = isHomeRecommend;
    }

    private Boolean onlinePayEnabled;
    public Boolean getOnlinePayEnabled() { return onlinePayEnabled; }
    public void setOnlinePayEnabled(Boolean value) { onlinePayEnabled = value; }
}
