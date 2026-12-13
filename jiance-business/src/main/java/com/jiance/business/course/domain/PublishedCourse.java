package com.jiance.business.course.domain;

import java.util.ArrayList;
import java.util.List;

/** 小程序课程查询结果，列表只关联最近一期，详情关联全部未关闭班期。 */
public class PublishedCourse extends BizCourse
{
    private static final long serialVersionUID = 1L;

    private List<BizCourseSchedule> schedules = new ArrayList<>();

    public List<BizCourseSchedule> getSchedules()
    {
        return schedules;
    }

    public void setSchedules(List<BizCourseSchedule> schedules)
    {
        this.schedules = schedules;
    }
}
