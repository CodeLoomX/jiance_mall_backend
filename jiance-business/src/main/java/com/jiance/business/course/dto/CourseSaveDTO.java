package com.jiance.business.course.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 认证课程新增 / 修改入参（学费统一以分传输）
 */
public class CourseSaveDTO
{
    /** 主键 ID（修改时必填） */
    private Long id;

    /** 课程名称 */
    @NotBlank(message = "课程名称不能为空")
    @Size(max = 120, message = "课程名称不能超过 120 个字符")
    private String name;

    /** 首页短标题 */
    @Size(max = 120, message = "首页短标题不能超过 120 个字符")
    private String shortTitle;

    /** 体系分类（H3C / RedHat） */
    @NotBlank(message = "请选择品牌体系分类")
    private String category;

    /** 课程学费（单位：分） */
    @NotNull(message = "课程学费不能为空")
    @Min(value = 0, message = "课程学费不能为负数")
    private Integer priceFen;

    /** 课时安排 */
    @NotBlank(message = "课时安排不能为空")
    @Size(max = 60, message = "课时安排不能超过 60 个字符")
    private String hoursDesc;

    /** 适合人群 */
    @Size(max = 200, message = "适合人群不能超过 200 个字符")
    private String audience;

    /** 授课方式 */
    @Size(max = 100, message = "授课方式不能超过 100 个字符")
    private String deliveryDesc;

    /** 课程封面图 URL */
    @Size(max = 500, message = "封面图地址不能超过 500 个字符")
    private String coverUrl;

    /** 课程简介 */
    private String intro;

    /** 是否首页热门展示（1是 0否） */
    private Integer isHomeRecommend;

    /** 排序号 */
    private Integer sortOrder;

    /** 上下架状态（1上架 0下架） */
    private String status;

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
}
