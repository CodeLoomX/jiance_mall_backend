package com.jiance.business.course.converter;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import com.jiance.business.course.constant.CourseConstants;
import com.jiance.business.course.domain.BizCourse;
import com.jiance.business.course.domain.BizCourseSchedule;
import com.jiance.business.course.vo.CourseCardVO;
import com.jiance.business.course.vo.CourseDetailVO;
import com.jiance.business.course.vo.CourseScheduleVO;

/**
 * 认证课程与开班计划实体/VO 转换器
 */
public final class CourseConverter
{
    private CourseConverter()
    {
    }

    public static CourseCardVO toCourseCardVO(BizCourse course, BizCourseSchedule nearestSchedule)
    {
        if (course == null)
        {
            return null;
        }
        CourseCardVO vo = new CourseCardVO();
        vo.setId(course.getId());
        vo.setName(course.getName());
        vo.setShortTitle(course.getShortTitle());
        vo.setCategory(course.getCategory());
        vo.setCategoryName(course.getCategoryName());
        vo.setCategoryIcon(course.getCategoryIcon());
        vo.setTotalHours(course.getTotalHours());
        vo.setTrainingDays(course.getTrainingDays());
        vo.setTeachingMode(course.getTeachingMode());
        vo.setClassType(course.getClassType());
        vo.setPriceFen(course.getPriceFen());
        vo.setOnlinePayEnabled(course.getOnlinePayEnabled());
        vo.setSaleVersion(course.getSaleVersion());
        vo.setHoursDesc(course.getHoursDesc());
        vo.setAudience(course.getAudience());
        vo.setDeliveryDesc(course.getDeliveryDesc());
        vo.setCoverUrl(course.getCoverUrl());
        vo.setIntro(course.getIntro());
        vo.setIsHomeRecommend(course.getIsHomeRecommend());
        boolean available = nearestSchedule != null && rank(nearestSchedule) == 0;
        vo.setCanEnroll(available);
        vo.setUnavailableReason(nearestSchedule == null ? "暂无班期" : nearestSchedule.getUnavailableReason());
        vo.setRemainingCount(nearestSchedule == null ? 0 : Math.max(0, nearestSchedule.getCapacity() - nearestSchedule.getEnrolledCount()));
        if (available)
        {
            vo.setNearestDeadline(nearestSchedule.getDeadline() != null ? nearestSchedule.getDeadline()
                : nearestSchedule.getStartDate().atTime(nearestSchedule.getStartTime()));
        }
        if (available || "时间待补全".equals(vo.getUnavailableReason()))
        {
            vo.setNearestStartDate(nearestSchedule.getStartDate());
            vo.setNearestScheduleName(nearestSchedule.getScheduleName());
        }
        return vo;
    }

    public static CourseScheduleVO toScheduleVO(BizCourseSchedule schedule)
    {
        if (schedule == null)
        {
            return null;
        }
        int capacity = schedule.getCapacity() != null ? schedule.getCapacity() : 0;
        int enrolled = schedule.getEnrolledCount() != null ? schedule.getEnrolledCount() : 0;
        int remaining = Math.max(capacity - enrolled, 0);
        boolean canEnroll = remaining > 0
            && (CourseConstants.ENROLL_OPEN.equals(schedule.getEnrollStatus())
                || CourseConstants.ENROLL_NEARLY_FULL.equals(schedule.getEnrollStatus()));

        CourseScheduleVO vo = new CourseScheduleVO();
        vo.setId(schedule.getId());
        vo.setVersion(schedule.getVersion());
        vo.setCourseId(schedule.getCourseId());
        vo.setCourseName(schedule.getCourseName());
        vo.setScheduleName(schedule.getScheduleName());
        vo.setStartDate(schedule.getStartDate());
        vo.setLocation(schedule.getLocation());
        vo.setStartTime(schedule.getStartTime());
        vo.setDeadline(schedule.getDeadline());
        vo.setEnrollmentOpen(schedule.getEnrollmentOpen());
        vo.setUnavailableReason(schedule.getUnavailableReason());
        vo.setCapacity(capacity);
        vo.setEnrolledCount(enrolled);
        vo.setRemainingCount(remaining);
        vo.setEnrollStatus(schedule.getEnrollStatus());
        vo.setCanEnroll(canEnroll);
        return vo;
    }

    public static List<CourseScheduleVO> toScheduleVOList(List<BizCourseSchedule> schedules)
    {
        if (schedules == null || schedules.isEmpty())
        {
            return Collections.emptyList();
        }
        return schedules.stream().map(CourseConverter::toScheduleVO).collect(Collectors.toList());
    }

    public static CourseDetailVO toCourseDetailVO(BizCourse course, List<BizCourseSchedule> schedules)
    {
        if (course == null)
        {
            return null;
        }
        CourseDetailVO vo = new CourseDetailVO();
        vo.setId(course.getId());
        vo.setName(course.getName());
        vo.setShortTitle(course.getShortTitle());
        vo.setCategory(course.getCategory());
        vo.setCategoryName(course.getCategoryName());
        vo.setCategoryIcon(course.getCategoryIcon());
        vo.setTotalHours(course.getTotalHours());
        vo.setTrainingDays(course.getTrainingDays());
        vo.setTeachingMode(course.getTeachingMode());
        vo.setClassType(course.getClassType());
        vo.setPriceFen(course.getPriceFen());
        vo.setOnlinePayEnabled(course.getOnlinePayEnabled());
        vo.setSaleVersion(course.getSaleVersion());
        vo.setHoursDesc(course.getHoursDesc());
        vo.setAudience(course.getAudience());
        vo.setDeliveryDesc(course.getDeliveryDesc());
        vo.setCoverUrl(course.getCoverUrl());
        vo.setIntro(course.getIntro());
        vo.setSchedules(toScheduleVOList(schedules));
        CourseCardVO card = toCourseCardVO(course, schedules.stream()
            .min(java.util.Comparator.comparingInt(CourseConverter::rank)).orElse(null));
        vo.setCanEnroll(card.getCanEnroll());
        vo.setRemainingCount(card.getRemainingCount());
        vo.setUnavailableReason(card.getUnavailableReason());
        vo.setNearestDeadline(card.getNearestDeadline());
        return vo;
    }

    /**
     * 根据已报名人数与限额推导招生状态；若显式设为 closed 则保留 closed
     */
    public static String deriveEnrollStatus(int enrolledCount, int capacity, String explicitStatus)
    {
        if (CourseConstants.ENROLL_CLOSED.equals(explicitStatus))
        {
            return CourseConstants.ENROLL_CLOSED;
        }
        if (enrolledCount >= capacity)
        {
            return CourseConstants.ENROLL_FULL;
        }
        if (capacity - enrolledCount <= CourseConstants.NEARLY_FULL_THRESHOLD)
        {
            return CourseConstants.ENROLL_NEARLY_FULL;
        }
        return CourseConstants.ENROLL_OPEN;
    }

    /** 同一优先级保留 SQL 已按开班时间排序的第一期。 */
    public static int rank(BizCourseSchedule schedule)
    {
        String reason = schedule.getUnavailableReason();
        if (reason == null) return 0;
        if ("已满班".equals(reason)) return 1;
        if ("时间待补全".equals(reason)) return 2;
        return "已开班".equals(reason) ? 4 : 3;
    }

}
