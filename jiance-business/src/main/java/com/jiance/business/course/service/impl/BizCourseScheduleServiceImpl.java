package com.jiance.business.course.service.impl;

import com.jiance.business.content.service.ContentCacheService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.jiance.business.course.constant.CourseConstants;
import com.jiance.business.course.converter.CourseConverter;
import com.jiance.business.course.domain.BizCourse;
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
        if (dto.getStartTime() == null) throw new ServiceException("请填写开班时刻");
        BizCourseSchedule entity = build(dto, 0);
        entity.setCreateBy(operator);
        entity.setUpdateBy(operator);
        cache.evictHomeInit();
        return scheduleMapper.insertSchedule(entity);
    }

    private BizCourseSchedule build(ScheduleSaveDTO dto, int occupied)
    {
        if (courseMapper.lockCourse(dto.getCourseId()) == null) throw new ServiceException("课程不存在");
        if (dto.getCapacity() < occupied) throw new ServiceException("容量不得低于当前占位 " + occupied);
        boolean open = Boolean.TRUE.equals(dto.getEnrollmentOpen());
        if (dto.getStartTime() == null)
            throw new ServiceException("请填写开班时刻");
        if (dto.getDeadline() == null)
            throw new ServiceException("请填写报名截止时间");
        if (!dto.getDeadline().isBefore(dto.getStartDate().atTime(dto.getStartTime())))
            throw new ServiceException("报名截止时间必须早于开班时间");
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
        // 订单模块接入时同时校验 hasOrders，保护占位已释放的历史订单。
        if (row.getEnrolledCount() > 0)
            throw new ServiceException("班期已有占位，不可删除或更换课程");
    }

    @Override
    @Transactional
    public int updateSchedule(ScheduleSaveDTO dto, String operator)
    {
        BizCourseSchedule row = lock(dto.getId());
        String conflict = "班期名额已更新，请刷新后再保存";
        if (!row.getVersion().equals(dto.getVersion())) throw new ServiceException(conflict);
        if (!row.getCourseId().equals(dto.getCourseId())) checkEmpty(row);
        if (row.getStartTime() != null && dto.getStartTime() == null) throw new ServiceException("请填写开班时刻");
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
        throw new ServiceException("报名名单待接入");
    }

    @Override
    @Transactional
    public boolean lockSeat(Long scheduleId)
    {
        BizCourseSchedule row = scheduleMapper.lockSchedule(scheduleId);
        return row != null && occupy(row.getCourseId(), row);
    }

    @Override
    @Transactional
    public boolean lockSeat(Long courseId, Long scheduleId)
    {
        return occupy(courseId, scheduleMapper.lockSchedule(scheduleId));
    }

    private boolean occupy(Long courseId, BizCourseSchedule row)
    {
        if (row == null || !row.getCourseId().equals(courseId) || row.getUnavailableReason() != null) return false;
        boolean success = scheduleMapper.incrementEnrolledWithLock(row.getId(), row.getVersion(), courseId) == 1;
        if (success) cache.evictHomeInit();
        return success;
    }

    @Override
    @Transactional
    public void releaseSeat(Long scheduleId)
    {
        if (scheduleMapper.decrementEnrolled(scheduleId) > 0) cache.evictHomeInit();
    }

    public List<String> conflicts(Long id, java.time.LocalDate date, String location)
    {
        if (date == null || location == null || location.isBlank())
            throw new ServiceException("请选择开班日期并填写地点", 400);
        return scheduleMapper.conflicts(id, date, location.trim());
    }
}
