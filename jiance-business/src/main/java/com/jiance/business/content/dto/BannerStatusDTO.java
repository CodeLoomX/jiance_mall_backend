package com.jiance.business.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 轮播图启停状态变更参数
 */
public class BannerStatusDTO
{
    /** 状态（1启用 0停用） */
    @NotBlank(message = "状态不能为空")
    @Pattern(regexp = "^[01]$", message = "状态值只能为 0 或 1")
    private String status;

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }
}
