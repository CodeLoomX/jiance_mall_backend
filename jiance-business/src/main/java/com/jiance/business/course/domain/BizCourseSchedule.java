package com.jiance.business.course.domain;

import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.jiance.common.core.domain.BaseEntity;

/**
 * 开班计划表 biz_course_schedule
 */
public class BizCourseSchedule extends BaseEntity
{
    private java.util.List<com.jiance.business.course.domain.Lesson> lessons;
    public java.util.List<com.jiance.business.course.domain.Lesson> getLessons() { return lessons; }
    public void setLessons(java.util.List<com.jiance.business.course.domain.Lesson> lessons) { this.lessons = lessons; }

    private static final long serialVersionUID = 1L;

    /** 主键 ID */
    private Long id;

    /** 关联课程 ID */
    private Long courseId;

    /** 关联课程名称（非表字段，联表查询展示） */
    private String courseName;

    /** 关联课程体系分类（非表字段，联表查询展示） */
    private String courseCategory;

    /** 班期名称（如：近期线下班 / 12月周末精讲班） */
    private String scheduleName;

    /** 开班日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    /** 实训室地点 */
    private String location;

    /** 计划招生限额 */
    private Integer capacity;

    /** 已报名/已锁定人数 */
    private Integer enrolledCount;

    /** 招生状态（open / nearly_full / full / closed / archived） */
    private String enrollStatus;

    /** 乐观锁版本号 */
    private Integer version;

    /** 逻辑删除标志（0正常 2删除） */
    private String delFlag;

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

    public String getCourseName()
    {
        return courseName;
    }

    public void setCourseName(String courseName)
    {
        this.courseName = courseName;
    }

    public String getCourseCategory()
    {
        return courseCategory;
    }

    public void setCourseCategory(String courseCategory)
    {
        this.courseCategory = courseCategory;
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

    public Integer getVersion()
    {
        return version;
    }

    public void setVersion(Integer version)
    {
        this.version = version;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }

    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "HH:mm:ss")
    private java.time.LocalTime startTime;
    public java.time.LocalTime getStartTime() { return startTime; }
    public void setStartTime(java.time.LocalTime startTime) { this.startTime = startTime; }

    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private java.time.LocalDateTime deadline;
    public java.time.LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(java.time.LocalDateTime deadline) { this.deadline = deadline; }

    private Boolean enrollmentOpen;
    public Boolean getEnrollmentOpen() { return enrollmentOpen; }
    public void setEnrollmentOpen(Boolean enrollmentOpen) { this.enrollmentOpen = enrollmentOpen; }

    private String unavailableReason;
    public String getUnavailableReason() { return unavailableReason; }
    public void setUnavailableReason(String unavailableReason) { this.unavailableReason = unavailableReason; }

    private Integer saleVersion;
    public Integer getSaleVersion() { return saleVersion; }
    public void setSaleVersion(Integer value) { saleVersion = value; }

    private Integer mockCount;
    public Integer getMockCount() { return mockCount; }
    public void setMockCount(Integer value) { mockCount = value; }
}
