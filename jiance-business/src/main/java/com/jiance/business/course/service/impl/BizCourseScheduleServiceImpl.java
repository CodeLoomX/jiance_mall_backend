package com.jiance.business.course.service.impl;

import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import com.jiance.common.utils.StringUtils;

/**
 * 开班计划服务实现
 */
@Service
public class BizCourseScheduleServiceImpl implements BizCourseScheduleService
{
    private static final Logger log = LoggerFactory.getLogger(BizCourseScheduleServiceImpl.class);

    private final BizCourseScheduleMapper scheduleMapper;
    private final BizCourseMapper courseMapper;

    public BizCourseScheduleServiceImpl(
        BizCourseScheduleMapper scheduleMapper,
        BizCourseMapper courseMapper)
    {
        this.scheduleMapper = scheduleMapper;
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
    @Transactional(rollbackFor = Exception.class)
    public int createSchedule(ScheduleSaveDTO dto, String operator)
    {
        BizCourse course = courseMapper.selectCourseById(dto.getCourseId());
        if (course == null)
        {
            throw new ServiceException("关联的认证课程不存在");
        }
        int enrolled = dto.getEnrolledCount() != null ? dto.getEnrolledCount() : 0;
        validateCapacityAndStatus(enrolled, dto.getCapacity(), dto.getEnrollStatus());

        BizCourseSchedule entity = new BizCourseSchedule();
        entity.setCourseId(dto.getCourseId());
        entity.setScheduleName(dto.getScheduleName().trim());
        entity.setStartDate(dto.getStartDate());
        entity.setLocation(dto.getLocation().trim());
        entity.setCapacity(dto.getCapacity());
        entity.setEnrolledCount(enrolled);
        entity.setEnrollStatus(CourseConverter.deriveEnrollStatus(enrolled, dto.getCapacity(), dto.getEnrollStatus()));
        entity.setVersion(0);
        entity.setDelFlag(CourseConstants.DEL_FLAG_NORMAL);
        entity.setCreateBy(operator);
        entity.setUpdateBy(operator);
        return scheduleMapper.insertSchedule(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateSchedule(ScheduleSaveDTO dto, String operator)
    {
        if (dto.getId() == null)
        {
            throw new ServiceException("班期 ID 不能为空");
        }
        BizCourseSchedule existing = getAdminScheduleById(dto.getId());
        BizCourse course = courseMapper.selectCourseById(dto.getCourseId());
        if (course == null)
        {
            throw new ServiceException("关联的认证课程不存在");
        }
        int enrolled = dto.getEnrolledCount() != null
            ? dto.getEnrolledCount()
            : (existing.getEnrolledCount() != null ? existing.getEnrolledCount() : 0);
        validateCapacityAndStatus(enrolled, dto.getCapacity(), dto.getEnrollStatus());

        BizCourseSchedule entity = new BizCourseSchedule();
        entity.setId(dto.getId());
        entity.setCourseId(dto.getCourseId());
        entity.setScheduleName(dto.getScheduleName().trim());
        entity.setStartDate(dto.getStartDate());
        entity.setLocation(dto.getLocation().trim());
        entity.setCapacity(dto.getCapacity());
        entity.setEnrolledCount(enrolled);
        entity.setEnrollStatus(CourseConverter.deriveEnrollStatus(enrolled, dto.getCapacity(), dto.getEnrollStatus()));
        entity.setUpdateBy(operator);
        return scheduleMapper.updateSchedule(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteSchedules(Long[] ids, String operator)
    {
        if (ids == null || ids.length == 0)
        {
            throw new ServiceException("请选择需要删除的开班计划");
        }
        return scheduleMapper.logicDeleteScheduleByIds(ids, operator);
    }

    @Override
    public List<ScheduleStudentVO> listScheduleStudents(Long scheduleId)
    {
        getAdminScheduleById(scheduleId);
        try
        {
            return scheduleMapper.selectScheduleStudents(scheduleId);
        }
        catch (Exception ex)
        {
            log.debug("Query schedule students degraded to empty list (trade_order may not exist yet): {}", ex.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean lockSeat(Long scheduleId)
    {
        BizCourseSchedule schedule = scheduleMapper.selectScheduleById(scheduleId);
        if (schedule == null)
        {
            return false;
        }
        int nextEnrolled = (schedule.getEnrolledCount() != null ? schedule.getEnrolledCount() : 0) + 1;
        if (nextEnrolled > schedule.getCapacity())
        {
            return false;
        }
        String nextStatus = CourseConverter.deriveEnrollStatus(nextEnrolled, schedule.getCapacity(), null);
        return scheduleMapper.incrementEnrolledWithLock(scheduleId, schedule.getVersion(), nextStatus) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releaseSeat(Long scheduleId)
    {
        BizCourseSchedule schedule = scheduleMapper.selectScheduleById(scheduleId);
        if (schedule == null)
        {
            return;
        }
        int nextEnrolled = Math.max((schedule.getEnrolledCount() != null ? schedule.getEnrolledCount() : 0) - 1, 0);
        String explicit = CourseConstants.ENROLL_CLOSED.equals(schedule.getEnrollStatus())
            ? CourseConstants.ENROLL_CLOSED : null;
        String nextStatus = CourseConverter.deriveEnrollStatus(nextEnrolled, schedule.getCapacity(), explicit);
        scheduleMapper.decrementEnrolled(scheduleId, nextStatus);
    }

    private void validateCapacityAndStatus(int enrolled, int capacity, String enrollStatus)
    {
        if (enrolled > capacity)
        {
            throw new ServiceException("已报名人数不能大于计划招生名额");
        }
        if (StringUtils.isNotEmpty(enrollStatus) && !CourseConstants.ALLOWED_ENROLL_STATUSES.contains(enrollStatus))
        {
            throw new ServiceException("不支持的班期招生状态：" + enrollStatus);
        }
    }
}
