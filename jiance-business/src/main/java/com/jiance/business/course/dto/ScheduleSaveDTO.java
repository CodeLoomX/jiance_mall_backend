package com.jiance.business.course.dto;

import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 开班计划新增 / 修改入参
 */
public class ScheduleSaveDTO
{
    /** 主键 ID（修改时必填） */
    private Long id;

    /** 关联课程 ID */
    @NotNull(message = "请选择所属课程")
    private Long courseId;

    /** 班期名称 */
    @NotBlank(message = "班期名称不能为空")
    @Size(max = 100, message = "班期名称不能超过 100 个字符")
    private String scheduleName;

    /** 开班日期 */
    @NotNull(message = "开班日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    /** 实训室地点 */
    @NotBlank(message = "实训室地点不能为空")
    @Size(max = 150, message = "实训室地点不能超过 150 个字符")
    private String location;

    /** 计划招生限额 */
    @NotNull(message = "计划名额不能为空")
    @Min(value = 1, message = "计划名额至少为 1 人")
    private Integer capacity;

    /** 已报名人数（可选，默认为 0） */
    @Min(value = 0, message = "已报名人数不能为负数")
    private Integer enrolledCount;

    /** 招生状态（可留空由系统按名额自动推导，或手动设为 closed 已截止） */
    private String enrollStatus;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getCourseId()
    {
        return courseId;
    }

    public void setCourseId(Long courseId)
    {
        this.courseId = courseId;
    }

    public String getScheduleName()
    {
        return scheduleName;
    }

    public void setScheduleName(String scheduleName)
    {
        this.scheduleName = scheduleName;
    }

    public LocalDate getStartDate()
    {
        return startDate;
    }

    public void setStartDate(LocalDate startDate)
    {
        this.startDate = startDate;
    }

    public String getLocation()
    {
        return location;
    }

    public void setLocation(String location)
    {
        this.location = location;
    }

    public Integer getCapacity()
    {
        return capacity;
    }

    public void setCapacity(Integer capacity)
    {
        this.capacity = capacity;
    }

    public Integer getEnrolledCount()
    {
        return enrolledCount;
    }

    public void setEnrolledCount(Integer enrolledCount)
    {
        this.enrolledCount = enrolledCount;
    }

    public String getEnrollStatus()
    {
        return enrollStatus;
    }

    public void setEnrollStatus(String enrollStatus)
    {
        this.enrollStatus = enrollStatus;
    }
}
