package com.jiance.business.content.dto;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 公告新增/编辑请求参数
 */
public class NoticeSaveDTO
{
    /** 主键 ID（编辑时必传） */
    private Long id;

    /** 公告标题 */
    @NotBlank(message = "公告标题不能为空")
    @Size(max = 150, message = "公告标题不能超过150个字符")
    private String title;

    /** 公告分类 */
    @NotBlank(message = "公告分类不能为空")
    @Size(max = 30, message = "公告分类不能超过30个字符")
    private String category;

    /** 列表摘要 */
    @Size(max = 300, message = "公告摘要不能超过300个字符")
    private String summary;

    /** 公告正文 */
    @NotBlank(message = "公告正文不能为空")
    private String content;

    /** 是否置顶（1是 0否） */
    private Integer isTop;

    /** 发布时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Date publishTime;

    /** 有效期截止时间（为空长期有效） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Date expireTime;

    /** 状态（0草稿/已撤回 1已发布） */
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

    public String getCategory()
    {
        return category;
    }

    public void setCategory(String category)
    {
        this.category = category;
    }

    public String getSummary()
    {
        return summary;
    }

    public void setSummary(String summary)
    {
        this.summary = summary;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public Integer getIsTop()
    {
        return isTop;
    }

    public void setIsTop(Integer isTop)
    {
        this.isTop = isTop;
    }

    public Date getPublishTime()
    {
        return publishTime;
    }

    public void setPublishTime(Date publishTime)
    {
        this.publishTime = publishTime;
    }

    public Date getExpireTime()
    {
        return expireTime;
    }

    public void setExpireTime(Date expireTime)
    {
        this.expireTime = expireTime;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    private String publishMode;
    public String getPublishMode() { return publishMode; }
    public void setPublishMode(String publishMode) { this.publishMode = publishMode; }

}
