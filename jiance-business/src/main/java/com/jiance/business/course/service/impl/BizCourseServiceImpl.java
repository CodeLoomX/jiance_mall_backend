package com.jiance.business.course.service.impl;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.course.constant.CourseConstants;
import com.jiance.business.course.converter.CourseConverter;
import com.jiance.business.course.domain.BizCourse;
import com.jiance.business.course.domain.BizCourseSchedule;
import com.jiance.business.course.dto.CourseQueryDTO;
import com.jiance.business.course.dto.CourseSaveDTO;
import com.jiance.business.course.mapper.BizCourseMapper;
import com.jiance.business.course.mapper.BizCourseScheduleMapper;
import com.jiance.business.course.service.BizCourseService;
import com.jiance.business.course.vo.CourseCardVO;
import com.jiance.business.course.vo.CourseDetailVO;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.StringUtils;

/**
 * 认证课程服务实现
 */
@Service
public class BizCourseServiceImpl implements BizCourseService
{
    private final BizCourseMapper courseMapper;
    private final BizCourseScheduleMapper scheduleMapper;
    private final ContentCacheService contentCacheService;

    public BizCourseServiceImpl(
        BizCourseMapper courseMapper,
        BizCourseScheduleMapper scheduleMapper,
        ContentCacheService contentCacheService)
    {
        this.courseMapper = courseMapper;
        this.scheduleMapper = scheduleMapper;
        this.contentCacheService = contentCacheService;
    }

    @Override
    public List<BizCourse> listAdminCourses(CourseQueryDTO query)
    {
        return courseMapper.selectCourseList(query);
    }

    @Override
    public List<BizCourse> listCourseOptions()
    {
        return courseMapper.selectCourseList(new CourseQueryDTO());
    }

    @Override
    public BizCourse getAdminCourseById(Long id)
    {
        BizCourse course = courseMapper.selectCourseById(id);
        if (course == null)
        {
            throw new ServiceException("认证课程不存在");
        }
        return course;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int createCourse(CourseSaveDTO dto, String operator)
    {
        validateCategory(dto.getCategory());
        BizCourse entity = buildCourseEntity(dto);
        entity.setCreateBy(operator);
        entity.setUpdateBy(operator);
        int rows = courseMapper.insertCourse(entity);
        contentCacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateCourse(CourseSaveDTO dto, String operator)
    {
        if (dto.getId() == null)
        {
            throw new ServiceException("课程 ID 不能为空");
        }
        getAdminCourseById(dto.getId());
        validateCategory(dto.getCategory());
        BizCourse entity = buildCourseEntity(dto);
        entity.setId(dto.getId());
        entity.setUpdateBy(operator);
        int rows = courseMapper.updateCourse(entity);
        contentCacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeCourseStatus(Long id, String status, String operator)
    {
        getAdminCourseById(id);
        int rows = courseMapper.updateCourseStatus(id, status, operator);
        contentCacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteCourses(Long[] ids, String operator)
    {
        if (ids == null || ids.length == 0)
        {
            throw new ServiceException("请选择需要删除的认证课程");
        }
        int activeScheduleCount = scheduleMapper.countActiveSchedulesByCourseIds(ids);
        if (activeScheduleCount > 0)
        {
            throw new ServiceException("所选课程下存在未删除的开班计划，请先删除对应班期或改用「下架」");
        }
        int rows = courseMapper.logicDeleteCourseByIds(ids, operator);
        contentCacheService.evictHomeInit();
        return rows;
    }

    @Override
    public List<CourseCardVO> listMiniappCourses(String category, String keyword)
    {
        String normalizedCategory = StringUtils.trimToNull(category);
        if (normalizedCategory != null && !CourseConstants.ALLOWED_CATEGORIES.contains(normalizedCategory))
        {
            return Collections.emptyList();
        }
        List<BizCourse> courses = courseMapper.selectPublishedCourseList(normalizedCategory, StringUtils.trimToNull(keyword));
        if (courses.isEmpty())
        {
            return Collections.emptyList();
        }
        List<Long> courseIds = courses.stream().map(BizCourse::getId).collect(Collectors.toList());
        List<BizCourseSchedule> nearestList = scheduleMapper.selectNearestSchedulesByCourseIds(courseIds);
        Map<Long, BizCourseSchedule> nearestMap = new HashMap<>();
        for (BizCourseSchedule schedule : nearestList)
        {
            nearestMap.putIfAbsent(schedule.getCourseId(), schedule);
        }
        return courses.stream()
            .map(c -> CourseConverter.toCourseCardVO(c, nearestMap.get(c.getId())))
            .collect(Collectors.toList());
    }

    @Override
    public CourseDetailVO getMiniappCourseDetail(Long id)
    {
        BizCourse course = courseMapper.selectPublishedCourseById(id);
        if (course == null)
        {
            throw new ServiceException("课程不存在或已下架");
        }
        List<BizCourseSchedule> schedules = scheduleMapper.selectSchedulesByCourseId(id);
        return CourseConverter.toCourseDetailVO(course, schedules);
    }

    private void validateCategory(String category)
    {
        if (!CourseConstants.ALLOWED_CATEGORIES.contains(category))
        {
            throw new ServiceException("不支持的课程品牌体系：" + category);
        }
    }

    private BizCourse buildCourseEntity(CourseSaveDTO dto)
    {
        BizCourse entity = new BizCourse();
        entity.setName(dto.getName().trim());
        entity.setShortTitle(StringUtils.isNotEmpty(dto.getShortTitle()) ? dto.getShortTitle().trim() : dto.getName().trim());
        entity.setCategory(dto.getCategory());
        entity.setPriceFen(dto.getPriceFen());
        entity.setHoursDesc(dto.getHoursDesc().trim());
        entity.setAudience(StringUtils.defaultString(dto.getAudience()));
        entity.setDeliveryDesc(StringUtils.isNotEmpty(dto.getDeliveryDesc()) ? dto.getDeliveryDesc().trim() : "线下实训 · 近期开班");
        entity.setCoverUrl(StringUtils.defaultString(dto.getCoverUrl()));
        entity.setIntro(StringUtils.defaultString(dto.getIntro()));
        entity.setIsHomeRecommend(dto.getIsHomeRecommend() != null && dto.getIsHomeRecommend() == 1 ? 1 : 0);
        entity.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 10);
        entity.setStatus(CourseConstants.STATUS_OFF.equals(dto.getStatus())
            ? CourseConstants.STATUS_OFF : CourseConstants.STATUS_ON);
        entity.setDelFlag(CourseConstants.DEL_FLAG_NORMAL);
        return entity;
    }
}
