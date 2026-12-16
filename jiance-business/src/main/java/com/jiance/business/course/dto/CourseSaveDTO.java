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

    private Long contactId;
    public Long getContactId() { return contactId; }
    public void setContactId(Long contactId) { this.contactId = contactId; }

    /** 课程名称 */
    @NotBlank(message = "课程名称不能为空")
    @Size(max = 120, message = "课程名称不能超过 120 个字符")
    private String name;

    /** 首页短标题 */
    @Size(max = 120, message = "首页短标题不能超过 120 个字符")
    private String shortTitle;

    /** 稳定的认证类别编码 */
    @NotBlank(message = "请选择品牌体系分类")
    private String category;

    /** 课程学费（单位：分） */
    @NotNull(message = "课程学费不能为空")
    @Min(value = 0, message = "课程学费不能为负数")
    @com.fasterxml.jackson.databind.annotation.JsonDeserialize(using = StrictInteger.class)
    private Integer priceFen;

    /** 适合人群 */
    @Size(max = 200, message = "适合人群不能超过 200 个字符")
    private String audience;

    /** 班型补充说明 */
    @Size(max = 100, message = "补充说明不能超过 100 个字符")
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

    @com.fasterxml.jackson.databind.annotation.JsonDeserialize(using = StrictInteger.class)
    private Integer totalHours;
    public Integer getTotalHours() { return totalHours; }
    public void setTotalHours(Integer totalHours) { this.totalHours = totalHours; }

    @com.fasterxml.jackson.databind.annotation.JsonDeserialize(using = StrictInteger.class)
    private Integer trainingDays;
    public Integer getTrainingDays() { return trainingDays; }
    public void setTrainingDays(Integer trainingDays) { this.trainingDays = trainingDays; }

    private String teachingMode;
    public String getTeachingMode() { return teachingMode; }
    public void setTeachingMode(String teachingMode) { this.teachingMode = teachingMode; }

    private String classType;
    public String getClassType() { return classType; }
    public void setClassType(String classType) { this.classType = classType; }


    private Boolean onlinePayEnabled;
    public Boolean getOnlinePayEnabled() { return onlinePayEnabled; }
    public void setOnlinePayEnabled(Boolean value) { onlinePayEnabled = value; }

    private String changeReason;
    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String value) { changeReason = value; }

    private Integer version;
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { version = value; }
}
