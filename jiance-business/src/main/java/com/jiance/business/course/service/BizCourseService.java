package com.jiance.business.course.service;

import java.util.List;
import com.jiance.business.course.domain.BizCourse;
import com.jiance.business.course.dto.CourseQueryDTO;
import com.jiance.business.course.dto.CourseSaveDTO;
import com.jiance.business.course.vo.CourseCardVO;
import com.jiance.business.course.vo.CourseDetailVO;

/**
 * 认证课程服务接口（管理端与小程序共用）
 */
public interface BizCourseService
{
    List<BizCourse> listAdminCourses(CourseQueryDTO query);

    List<BizCourse> listCourseOptions();

    BizCourse getAdminCourseById(Long id);

    int createCourse(CourseSaveDTO dto, String operator);

    int updateCourse(CourseSaveDTO dto, String operator);

    int changeCourseStatus(Long id, String status, Integer version, String operator);

    int deleteCourses(Long[] ids, String operator);

    int moveCourse(Long id, String direction, String operator);

    /** 小程序端：仅查询已上架课程，并附带最近一期开放班期日期 */
    List<CourseCardVO> listMiniappCourses(String category, String keyword);

    /** 小程序端：仅查询已上架课程详情及关联开放/可展示班期 */
    CourseDetailVO getMiniappCourseDetail(Long id);
}
