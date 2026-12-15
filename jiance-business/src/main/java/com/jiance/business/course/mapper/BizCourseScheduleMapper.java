package com.jiance.business.course.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.jiance.business.course.domain.BizCourseSchedule;
import com.jiance.business.course.dto.ScheduleQueryDTO;
import com.jiance.business.course.vo.ScheduleStudentVO;

/**
 * 开班计划数据访问接口
 */
public interface BizCourseScheduleMapper
{
    List<BizCourseSchedule> selectScheduleList(ScheduleQueryDTO query);

    BizCourseSchedule selectScheduleById(@Param("id") Long id);

    int insertSchedule(BizCourseSchedule schedule);

    int updateSchedule(BizCourseSchedule schedule);

    int logicDeleteScheduleByIds(@Param("ids") Long[] ids, @Param("updateBy") String updateBy);

    int countActiveSchedulesByCourseIds(@Param("courseIds") Long[] courseIds);

    List<ScheduleStudentVO> selectScheduleStudents(@Param("scheduleId") Long scheduleId);

    BizCourseSchedule lockSchedule(@Param("id") Long id);
    boolean hasOrders(@Param("id") Long id);
    int saveHistory(@Param("id") Long id, @Param("operator") String operator);
    List<String> conflicts(@Param("id") Long id, @Param("date") java.time.LocalDate date,
                           @Param("location") String location);

}
