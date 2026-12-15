package com.jiance.business.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 课程上下架状态修改入参
 */
public class CourseStatusDTO
{
    @NotBlank(message = "状态不能为空")
    @Pattern(regexp = "^[01]$", message = "状态仅支持 1（上架）或 0（下架）")
    private String status;

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    private Integer version;
    public Integer getVersion() { return version; }
    public void setVersion(Integer value) { version = value; }
}
