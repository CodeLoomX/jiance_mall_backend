package com.jiance.business.course.vo;

import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 班期对外展示 VO（含余量与是否可报名标记）
 */
public class CourseScheduleVO
{
    private Long id;
    private Long courseId;
    private String courseName;
    private String scheduleName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    private String location;
    private Integer capacity;
    private Integer enrolledCount;
    private Integer remainingCount;
    private String enrollStatus;
    private Boolean canEnroll;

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

    public Integer getRemainingCount()
    {
        return remainingCount;
    }

    public void setRemainingCount(Integer remainingCount)
    {
        this.remainingCount = remainingCount;
    }

    public String getEnrollStatus()
    {
        return enrollStatus;
    }

    public void setEnrollStatus(String enrollStatus)
    {
        this.enrollStatus = enrollStatus;
    }

    public Boolean getCanEnroll()
    {
        return canEnroll;
    }

    public void setCanEnroll(Boolean canEnroll)
    {
        this.canEnroll = canEnroll;
    }
}
