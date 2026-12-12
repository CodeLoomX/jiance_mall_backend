package com.jiance.business.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 公告发布/撤回状态变更参数
 */
public class NoticeStatusDTO
{
    /** 状态（0草稿/已撤回 1已发布） */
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
