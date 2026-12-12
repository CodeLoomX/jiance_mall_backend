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

    List<BizCourseSchedule> selectSchedulesByCourseId(@Param("courseId") Long courseId);

    List<BizCourseSchedule> selectNearestSchedulesByCourseIds(@Param("courseIds") List<Long> courseIds);

    BizCourseSchedule selectScheduleById(@Param("id") Long id);

    int insertSchedule(BizCourseSchedule schedule);

    int updateSchedule(BizCourseSchedule schedule);

    int logicDeleteScheduleByIds(@Param("ids") Long[] ids, @Param("updateBy") String updateBy);

    int countActiveSchedulesByCourseIds(@Param("courseIds") Long[] courseIds);

    /**
     * 乐观锁占用 1 个班期名额（供后续订单模块复用）
     */
    int incrementEnrolledWithLock(@Param("id") Long id, @Param("version") Integer version, @Param("nextStatus") String nextStatus);

    /**
     * 释放 1 个班期名额（供后续关单/退费模块复用）
     */
    int decrementEnrolled(@Param("id") Long id, @Param("nextStatus") String nextStatus);

    /**
     * 查询某班期已报名学员名单（关联 trade_order，表未创建时由 Service 捕获优雅降级）
     */
    List<ScheduleStudentVO> selectScheduleStudents(@Param("scheduleId") Long scheduleId);
}
