package com.jiance.business.course.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import com.jiance.business.course.domain.BizCourse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.course.converter.CourseConverter;
import com.jiance.business.course.domain.BizCourseSchedule;
import com.jiance.business.course.dto.ScheduleQueryDTO;
import com.jiance.business.course.dto.ScheduleSaveDTO;
import com.jiance.business.course.mapper.BizCourseMapper;
import com.jiance.business.course.mapper.BizCourseScheduleMapper;
import com.jiance.business.course.service.BizCourseScheduleService;
import com.jiance.business.course.vo.ScheduleStudentVO;
import com.jiance.common.exception.ServiceException;

/**
 * 开班计划服务实现
 */
@Service
public class BizCourseScheduleServiceImpl implements BizCourseScheduleService
{

    private final BizCourseScheduleMapper scheduleMapper;
    private final BizCourseMapper courseMapper;
    private final ContentCacheService cache;

    public BizCourseScheduleServiceImpl(
        BizCourseScheduleMapper scheduleMapper,
        BizCourseMapper courseMapper, ContentCacheService cache)
    {
        this.scheduleMapper = scheduleMapper;
        this.cache = cache;
        this.courseMapper = courseMapper;
    }

    @Override
    public List<BizCourseSchedule> listAdminSchedules(ScheduleQueryDTO query)
    {
        return scheduleMapper.selectScheduleList(query);
    }

    @Override
    public BizCourseSchedule getAdminScheduleById(Long id)
    {
        BizCourseSchedule schedule = scheduleMapper.selectScheduleById(id);
        if (schedule == null)
        {
            throw new ServiceException("开班计划不存在");
        }
        return schedule;
    }

    @Override
    @Transactional
    public int createSchedule(ScheduleSaveDTO dto, String operator)
    {
        dto.setId(null);
        BizCourseSchedule entity = build(dto, 0);
        entity.setCreateBy(operator);
        entity.setUpdateBy(operator);
        cache.evictHomeInit();
        return scheduleMapper.insertSchedule(entity);
    }

    private BizCourseSchedule build(ScheduleSaveDTO dto, int occupied)
    {
        BizCourse course = courseMapper.lockCourse(dto.getCourseId());
        if (course == null) throw new ServiceException("课程不存在");
        if (dto.getCapacity() < occupied) throw new ServiceException("容量不得低于当前占位 " + occupied);
        boolean open = Boolean.TRUE.equals(dto.getEnrollmentOpen());
        if (dto.getStartTime() == null)
            throw new ServiceException("请填写开班时刻");
        if (dto.getDeadline() == null)
            throw new ServiceException("请填写报名截止时间");
        if (!dto.getDeadline().isBefore(dto.getStartDate().atTime(dto.getStartTime())))
            throw new ServiceException("报名截止时间必须早于开班时间");
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Shanghai"));
        if (dto.getId() == null && !dto.getStartDate().atTime(dto.getStartTime()).isAfter(now))
            throw new ServiceException("新班期请选择未来的开班时间");
        if (open && !"1".equals(course.getStatus()))
            throw new ServiceException("课程已下架，请先上架或关闭报名");
        if (open && !dto.getDeadline().isAfter(now))
            throw new ServiceException("报名截止时间已过，请调整时间或关闭报名");
        BizCourseSchedule entity = new BizCourseSchedule();
        entity.setCourseId(dto.getCourseId());
        entity.setScheduleName(dto.getScheduleName().trim());
        entity.setStartDate(dto.getStartDate());
        entity.setStartTime(dto.getStartTime());
        entity.setDeadline(dto.getDeadline());
        entity.setEnrollmentOpen(open);
        entity.setLocation(dto.getLocation().trim());
        entity.setCapacity(dto.getCapacity());
        entity.setEnrollStatus(CourseConverter.deriveEnrollStatus(occupied, dto.getCapacity(), open ? null : "closed"));
        return entity;
    }

    private BizCourseSchedule lock(Long id)
    {
        BizCourseSchedule row = scheduleMapper.lockSchedule(id);
        if (row == null) throw new ServiceException("班期不存在");
        return row;
    }

    private void checkEmpty(BizCourseSchedule row)
    {
        if (row.getEnrolledCount() > 0 || scheduleMapper.hasOrders(row.getId()))
            throw new ServiceException("班期有占位或历史订单，不可删除或更换课程");
    }

    @Override
    @Transactional
    public int updateSchedule(ScheduleSaveDTO dto, String operator)
    {
        courseMapper.lockCourse(dto.getCourseId());
        BizCourseSchedule row = lock(dto.getId());
        String conflict = "班期名额已更新，请刷新后再保存";
        if (!row.getVersion().equals(dto.getVersion())) throw new ServiceException(conflict);
        if (!row.getCourseId().equals(dto.getCourseId())) checkEmpty(row);
        BizCourseSchedule entity = build(dto, row.getEnrolledCount());
        entity.setId(row.getId());
        entity.setVersion(dto.getVersion());
        entity.setUpdateBy(operator);
        scheduleMapper.saveHistory(row.getId(), operator);
        if (scheduleMapper.updateSchedule(entity) != 1) throw new ServiceException(conflict);
        cache.evictHomeInit();
        return 1;
    }

    @Override
    @Transactional
    public int deleteSchedules(Long[] ids, String operator)
    {
        if (ids == null || ids.length == 0) throw new ServiceException("请先选择班期");
        for (Long id : ids) checkEmpty(lock(id));
        cache.evictHomeInit();
        return scheduleMapper.logicDeleteScheduleByIds(ids, operator);
    }

    @Override
    public List<ScheduleStudentVO> listScheduleStudents(Long scheduleId)
    {
        getAdminScheduleById(scheduleId);
        return scheduleMapper.selectScheduleStudents(scheduleId);
    }

    @Override
    public List<String> conflicts(Long id, LocalDate date, String location)
    {
        if (date == null || location == null || location.isBlank())
            throw new ServiceException("请选择开班日期并填写地点", 400);
        return scheduleMapper.conflicts(id, date, location.trim());
    }
}
