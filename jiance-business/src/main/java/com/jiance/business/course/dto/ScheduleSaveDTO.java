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
    private java.util.List<com.jiance.business.course.domain.Lesson> lessons;
    public java.util.List<com.jiance.business.course.domain.Lesson> getLessons() { return lessons; }
    public void setLessons(java.util.List<com.jiance.business.course.domain.Lesson> lessons) { this.lessons = lessons; }

    /** 主键 ID（修改时必填） */
    private Long id;

    private Long courseId;
    private boolean mixed;
    public boolean isMixed() { return mixed; }
    public void setMixed(boolean mixed) { this.mixed = mixed; }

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
    @com.fasterxml.jackson.databind.annotation.JsonDeserialize(using = StrictInteger.class)
    private Integer capacity;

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


    @com.fasterxml.jackson.databind.annotation.JsonDeserialize(using = StrictInteger.class)
    private Integer version;
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }


    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "HH:mm:ss")
    private java.time.LocalTime startTime;
    public java.time.LocalTime getStartTime() { return startTime; }
    public void setStartTime(java.time.LocalTime startTime) { this.startTime = startTime; }

    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private java.time.LocalDateTime deadline;
    public java.time.LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(java.time.LocalDateTime deadline) { this.deadline = deadline; }

    private boolean historical;
    public boolean isHistorical() { return historical; }
    public void setHistorical(boolean historical) { this.historical = historical; }

    private Boolean enrollmentOpen;
    public Boolean getEnrollmentOpen() { return enrollmentOpen; }
    public void setEnrollmentOpen(Boolean enrollmentOpen) { this.enrollmentOpen = enrollmentOpen; }

}
