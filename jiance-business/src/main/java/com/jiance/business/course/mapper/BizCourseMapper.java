package com.jiance.business.course.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.jiance.business.course.domain.BizCourse;
import com.jiance.business.course.domain.PublishedCourse;
import com.jiance.business.course.dto.CourseQueryDTO;

/**
 * 认证课程数据访问接口
 */
public interface BizCourseMapper
{
    List<BizCourse> selectCourseList(CourseQueryDTO query);

    List<PublishedCourse> selectPublishedCourseList(@Param("category") String category, @Param("keyword") String keyword);

    BizCourse selectCourseById(@Param("id") Long id);

    PublishedCourse selectPublishedCourseById(@Param("id") Long id);

    int insertCourse(BizCourse course);

    int updateCourse(BizCourse course);

    int updateCourseStatus(@Param("id") Long id, @Param("status") String status, @Param("updateBy") String updateBy);

    int logicDeleteCourseByIds(@Param("ids") Long[] ids, @Param("updateBy") String updateBy);
    BizCourse lockCourse(@Param("id") Long id);
    List<Long> lockAllCourseIdsOrdered();
    int updateCourseSortOrder(@Param("id") Long id, @Param("sortOrder") int sortOrder, @Param("updateBy") String updateBy);

}
