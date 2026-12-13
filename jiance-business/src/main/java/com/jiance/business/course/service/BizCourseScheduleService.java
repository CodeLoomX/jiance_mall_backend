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

    /** 查看某班期已报名学员名单（一期提示待接入） */
    List<ScheduleStudentVO> listScheduleStudents(Long scheduleId);

    /** 乐观锁占用 1 个班期席位（预留供后续 order 模块复用） */
    boolean lockSeat(Long scheduleId);

    /** 释放 1 个班期席位（预留供后续关单/退费模块复用） */
    void releaseSeat(Long scheduleId);

    boolean lockSeat(Long courseId, Long scheduleId);
    List<String> conflicts(Long id, java.time.LocalDate date, String location);

}
