package com.jiance.business.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 公告分类保存 DTO
 */
public class NoticeCategorySaveDTO
{
    @Pattern(regexp = "^$|^[a-zA-Z0-9_-]{2,30}$", message = "分类编码仅支持 2-30 位字母、数字、下划线或短横线")
    private String code;

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 40, message = "分类名称不能超过 40 个字符")
    private String name;

    private String status;

    public String getCode()
    {
        return code;
    }

    public void setCode(String code)
    {
        this.code = code;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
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
