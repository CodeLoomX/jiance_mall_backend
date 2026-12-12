package com.jiance.business.content.dto;

import java.util.Map;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 企业/学院介绍配置保存请求参数
 */
public class IntroSaveDTO
{
    /** 主名称（如“建策科技” / “南京工匠学院”） */
    @NotBlank(message = "主名称不能为空")
    @Size(max = 100, message = "主名称不能超过100个字符")
    private String title;

    /** 结构化配置内容（JSON 对象） */
    @NotNull(message = "配置内容不能为空")
    private Map<String, Object> content;

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public Map<String, Object> getContent()
    {
        return content;
    }

    public void setContent(Map<String, Object> content)
    {
        this.content = content;
    }
}
