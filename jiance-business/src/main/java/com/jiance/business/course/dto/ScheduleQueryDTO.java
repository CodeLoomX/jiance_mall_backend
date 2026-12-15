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

    /** 筛选项。closed 仅指已截止，paused、unconfirmed、started、offline 分别筛选手动关闭、时间待补全、已开班和课程下架。 */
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

    private String month;
    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }

}
