package com.jiance.business.course.service;

import java.util.List;
import com.jiance.business.course.domain.BizCourseSchedule;
import com.jiance.business.course.dto.ScheduleQueryDTO;
import com.jiance.business.course.dto.ScheduleSaveDTO;
import com.jiance.business.course.vo.ScheduleStudentVO;

/**
 * 开班计划服务接口
 */
public interface BizCourseScheduleService
{
    List<BizCourseSchedule> listAdminSchedules(ScheduleQueryDTO query);

    BizCourseSchedule getAdminScheduleById(Long id);

    int createSchedule(ScheduleSaveDTO dto, String operator);

    int updateSchedule(ScheduleSaveDTO dto, String operator);

    int deleteSchedules(Long[] ids, String operator);

    /** 查看某班期已报名学员名单 */
    List<ScheduleStudentVO> listScheduleStudents(Long scheduleId);

    List<String> conflicts(Long id, java.time.LocalDate date, String location);

}
