package com.jiance.business.content.vo;

import java.io.Serializable;

/**
 * 全局搜索工匠视频卡片 VO（只读聚合自 biz_craftsman_video，严禁返回视频流地址）
 */
public class HomeVideoCardVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String title;
    private String category;
    private String lecturer;
    private String coverUrl;
    private String tag;
    private String playMode;
    private Integer durationSec;
    private Integer learnersCount;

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

    public String getLecturer()
    {
        return lecturer;
    }

    public void setLecturer(String lecturer)
    {
        this.lecturer = lecturer;
    }

    public String getCoverUrl()
    {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl)
    {
        this.coverUrl = coverUrl;
    }

    public String getTag()
    {
        return tag;
    }

    public void setTag(String tag)
    {
        this.tag = tag;
    }

    public String getPlayMode()
    {
        return playMode;
    }

    public void setPlayMode(String playMode)
    {
        this.playMode = playMode;
    }

    public Integer getDurationSec()
    {
        return durationSec;
    }

    public void setDurationSec(Integer durationSec)
    {
        this.durationSec = durationSec;
    }

    public Integer getLearnersCount()
    {
        return learnersCount;
    }

    public void setLearnersCount(Integer learnersCount)
    {
        this.learnersCount = learnersCount;
    }
}
