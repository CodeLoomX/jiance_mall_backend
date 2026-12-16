package com.jiance.business.course.dto;

/**
 * 开班计划查询参数
 */
public class ScheduleQueryDTO
{
    /** 关联课程 ID */
    private Long courseId;

    /** 班期名称（模糊查询） */
    private String scheduleName;

    /** assignable 只列出时刻完整、允许分配、未开班且有剩余名额的班级。 */
    private String enrollStatus;

    /** 实训室地点（模糊查询） */
    private String location;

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

    public String getEnrollStatus()
    {
        return enrollStatus;
    }

    public void setEnrollStatus(String enrollStatus)
    {
        this.enrollStatus = enrollStatus;
    }

    public String getLocation()
    {
        return location;
    }

    public void setLocation(String location)
    {
        this.location = location;
    }

    private boolean unmatchedOnly;
    public boolean isUnmatchedOnly() { return unmatchedOnly; }
    public void setUnmatchedOnly(boolean unmatchedOnly) { this.unmatchedOnly = unmatchedOnly; }

    private String month;
    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }

}
