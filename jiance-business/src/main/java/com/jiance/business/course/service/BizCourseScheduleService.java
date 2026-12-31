package com.jiance.business.course.service;

import java.util.List;
import com.jiance.business.course.domain.Lesson;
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

    /** 名单与班期人数来自同一个读取时点。 */
    record Roster(BizCourseSchedule plan, List<ScheduleStudentVO> students) {
        public long registered() {
            return students.stream().filter(row -> !"mock".equals(row.getPayMethod())).count();
        }
        public long unmatched() {
            return Math.max(0L, plan.getEnrolledCount() - plan.getMockCount() - registered());
        }
    }

    Roster getRoster(Long scheduleId);

    List<String> conflicts(Long id, java.time.LocalDate date, String location);

    List<String> roomConflicts(Long id, String location, List<Lesson> lessons);
}
