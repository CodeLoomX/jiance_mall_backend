package com.jiance.business.course.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.course.constant.CourseConstants;
import com.jiance.business.order.TradeData;
import com.jiance.business.course.converter.CourseConverter;
import com.jiance.business.course.domain.BizCourse;
import com.jiance.business.course.domain.PublishedCourse;
import com.jiance.business.course.dto.CourseQueryDTO;
import com.jiance.business.course.dto.CourseSaveDTO;
import com.jiance.business.course.mapper.BizCourseMapper;
import com.jiance.business.course.mapper.CategoryMapper;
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
    private final TradeData trade;
    private final CategoryMapper categories;
    private final BizCourseMapper courseMapper;
    private final BizCourseScheduleMapper scheduleMapper;
    private final ContentCacheService contentCacheService;

    public BizCourseServiceImpl(
        TradeData trade, CategoryMapper categories,
        BizCourseMapper courseMapper,
        BizCourseScheduleMapper scheduleMapper,
        ContentCacheService contentCacheService)
    {
        this.trade = trade;
        this.categories = categories;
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
        BizCourse entity = buildCourseEntity(dto, null);
        entity.setCreateBy(operator);
        entity.setUpdateBy(operator);
        int rows = courseMapper.insertCourse(entity);
        normalizeCourseOrder(operator);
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
        BizCourse existing = courseMapper.lockCourse(dto.getId());
        if (existing == null) throw new ServiceException("课程不存在");
        if (!existing.getVersion().equals(dto.getVersion())) throw new ServiceException("课程已更新，请刷新后重试");
        if ("1".equals(existing.getStatus()) && !existing.getPriceFen().equals(dto.getPriceFen()))
            throw new ServiceException("请先下架课程再修改学费");
        if (!existing.getStatus().equals(dto.getStatus()))
            throw new ServiceException("请单独操作上架或下架");
        if (dto.getOnlinePayEnabled() == null) dto.setOnlinePayEnabled(existing.getOnlinePayEnabled());
        BizCourse entity = buildCourseEntity(dto, existing.getSortOrder());
        entity.setId(dto.getId());
        entity.setUpdateBy(operator);
        if (!existing.getOnlinePayEnabled().equals(entity.getOnlinePayEnabled())) {
            boolean online = entity.getOnlinePayEnabled();
            trade.event("course",entity.getId(),null,operator,online?"开启在线支付":"关闭在线支付",
                TradeData.clean(dto.getChangeReason(),300));
        }
        if (!existing.getPriceFen().equals(entity.getPriceFen()))
            trade.event("course",entity.getId(),null,operator,"调整学费",existing.getPriceFen()+" → "+entity.getPriceFen()+" 分");
        int rows = courseMapper.updateCourse(entity);
        if (dto.getSortOrder() != null) normalizeCourseOrder(operator);
        contentCacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeCourseStatus(Long id, String status, Integer version, String operator)
    {
        BizCourse existing = courseMapper.lockCourse(id);
        if (existing == null) throw new ServiceException("课程不存在");
        if (!existing.getVersion().equals(version)) throw new ServiceException("课程已更新，请刷新后重试");
        if ("1".equals(status)) validateForSale(existing);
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
        for (Long id : ids) courseMapper.lockCourse(id);
        int activeScheduleCount = scheduleMapper.countActiveSchedulesByCourseIds(ids);
        if (activeScheduleCount > 0)
        {
            throw new ServiceException("所选课程下存在未删除的开班计划，请先删除对应班期或改用「下架」");
        }
        int rows = courseMapper.logicDeleteCourseByIds(ids, operator);
        normalizeCourseOrder(operator);
        contentCacheService.evictHomeInit();
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int moveCourse(Long id, String direction, String operator)
    {
        List<Long> ordered = new ArrayList<>(courseMapper.lockAllCourseIdsOrdered());
        int idx = ordered.indexOf(id);
        if (idx < 0) throw new ServiceException("认证课程不存在");
        int target = switch (direction == null ? "" : direction)
        {
            case "top" -> 0;
            case "up" -> Math.max(0, idx - 1);
            case "down" -> Math.min(ordered.size() - 1, idx + 1);
            default -> throw new ServiceException("不支持的调序方向");
        };
        if (target != idx)
        {
            Long item = ordered.remove(idx);
            ordered.add(target, item);
        }
        for (int i = 0; i < ordered.size(); i++)
        {
            courseMapper.updateCourseSortOrder(ordered.get(i), i + 1, operator);
        }
        contentCacheService.evictHomeInit();
        return 1;
    }

    private void normalizeCourseOrder(String operator)
    {
        List<Long> ordered = courseMapper.lockAllCourseIdsOrdered();
        for (int i = 0; i < ordered.size(); i++)
        {
            courseMapper.updateCourseSortOrder(ordered.get(i), i + 1, operator);
        }
    }

    @Override
    public List<CourseCardVO> listMiniappCourses(String category, String keyword)
    {
        String normalizedCategory = StringUtils.trimToNull(category);
        return courseMapper.selectPublishedCourseList(normalizedCategory, StringUtils.trimToNull(keyword)).stream()
            .map(c -> CourseConverter.toCourseCardVO(c, c.getSchedules().stream()
                .min(Comparator.comparingInt(CourseConverter::rank)).orElse(null)))
            .toList();
    }

    @Override
    public CourseDetailVO getMiniappCourseDetail(Long id)
    {
        PublishedCourse course = courseMapper.selectPublishedCourseById(id);
        if (course == null)
        {
            throw new ServiceException("课程不存在或已下架", 404);
        }
        return CourseConverter.toCourseDetailVO(course, course.getSchedules());
    }

    private void validateForSale(BizCourse course)
    {
        if (!course.getOnlinePayEnabled()) trade.requireAdvisor();
        if (!"1".equals(categories.lockStatus(course.getCategory())))
            throw new ServiceException("请先启用认证类别");
        if (StringUtils.isBlank(course.getName()) || StringUtils.isBlank(course.getIntro())
            || course.getPriceFen() <= 0 || course.getTotalHours() == null || course.getTotalHours() <= 0)
            throw new ServiceException("上架前请填写名称、简介、正数学费和课时");
    }

    private BizCourse buildCourseEntity(CourseSaveDTO dto, Integer fallbackSortOrder)
    {
        BizCourse entity = new BizCourse();
        entity.setName(dto.getName().trim());
        entity.setShortTitle(StringUtils.isNotEmpty(dto.getShortTitle()) ? dto.getShortTitle().trim() : dto.getName().trim());
        entity.setCategory(dto.getCategory());
        entity.setPriceFen(dto.getPriceFen());
        entity.setOnlinePayEnabled(!Boolean.FALSE.equals(dto.getOnlinePayEnabled()));
        Integer hours = dto.getTotalHours();
        Integer days = dto.getTrainingDays();
        if (hours == null || hours < 1 || (days != null && days < 1))
            throw new ServiceException("总课时和培训天数须为正整数，天数可留空");
        if (dto.getTeachingMode() == null || !Set.of("线下实训", "在线直播", "混合授课").contains(dto.getTeachingMode()))
            throw new ServiceException("请选择授课方式");
        if (StringUtils.length(dto.getClassType()) > 60) throw new ServiceException("班型不能超过60字");
        entity.setTotalHours(hours);
        entity.setTrainingDays(days);
        entity.setHoursDesc(hours + "课时" + (days == null ? "" : "（" + days + "天）"));
        entity.setTeachingMode(dto.getTeachingMode());
        entity.setClassType(dto.getClassType());
        entity.setAudience(StringUtils.defaultString(dto.getAudience()));
        entity.setDeliveryDesc(StringUtils.defaultString(dto.getDeliveryDesc()).trim());
        entity.setCoverUrl(StringUtils.defaultString(dto.getCoverUrl()));
        entity.setIntro(StringUtils.defaultString(dto.getIntro()));
        entity.setIsHomeRecommend(dto.getIsHomeRecommend() != null && dto.getIsHomeRecommend() == 1 ? 1 : 0);
        entity.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : (fallbackSortOrder != null ? fallbackSortOrder : 999999));
        entity.setStatus("1".equals(dto.getStatus()) ? "1" : "0");
        if ("1".equals(entity.getStatus())) validateForSale(entity);
        else if (categories.lockStatus(entity.getCategory()) == null) throw new ServiceException("认证类别不存在");
        entity.setDelFlag(CourseConstants.DEL_FLAG_NORMAL);
        return entity;
    }
}
