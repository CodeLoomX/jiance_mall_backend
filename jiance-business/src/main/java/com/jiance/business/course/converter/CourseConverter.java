package com.jiance.business.course.converter;

import com.jiance.business.course.constant.CourseConstants;
import com.jiance.business.course.domain.BizCourse;
import com.jiance.business.course.vo.CourseCardVO;
import com.jiance.business.course.vo.CourseDetailVO;

public final class CourseConverter
{
    private CourseConverter() {}

    public static CourseCardVO toCourseCardVO(BizCourse course) {
        return copyCourse(course, new CourseCardVO());
    }

    public static CourseDetailVO toCourseDetailVO(BizCourse course) {
        return copyCourse(course, new CourseDetailVO());
    }

    private static <T extends CourseCardVO> T copyCourse(BizCourse course, T vo) {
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
        return vo;
    }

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
}
