package com.jiance.business.course.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;
import java.util.List;
import com.jiance.business.course.domain.Lesson;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.jiance.business.course.converter.CourseConverter;
import com.jiance.business.course.domain.BizCourseSchedule;
import com.jiance.business.course.dto.ScheduleQueryDTO;
import com.jiance.business.course.dto.ScheduleSaveDTO;
import com.jiance.business.course.mapper.BizCourseMapper;
import com.jiance.business.course.mapper.BizCourseScheduleMapper;
import com.jiance.business.course.service.BizCourseScheduleService;
import com.jiance.business.order.TradeData;
import com.jiance.business.order.ClassTimetable;
import com.jiance.business.order.CourseJourney;
import com.jiance.common.utils.SecurityUtils;
import static com.jiance.business.course.constant.CourseConstants.ENROLL_ARCHIVED;
import com.jiance.common.exception.ServiceException;

/**
 * 开班计划服务实现
 */
@Service
public class BizCourseScheduleServiceImpl implements BizCourseScheduleService
{

    private final BizCourseScheduleMapper scheduleMapper;
    private final BizCourseMapper courseMapper;
    private final TradeData db;

    public BizCourseScheduleServiceImpl(
        BizCourseScheduleMapper scheduleMapper,
        BizCourseMapper courseMapper, TradeData db)
    {
        this.db = db;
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
        schedule.setLessons(ClassTimetable.load(db,id));
        return schedule;
    }

    @Override
    @Transactional
    public int createSchedule(ScheduleSaveDTO dto, String operator)
    {
        dto.setId(null);
        if (!dto.isHistorical()) {
            if (dto.isMixed() == (dto.getCourseId() != null))
                throw new ServiceException("请选择对应课程或跨课合班", 400);
            if (!dto.isMixed() && courseMapper.lockCourse(dto.getCourseId()) == null)
                throw new ServiceException("课程不存在，请重新选择", 409);
        }
        BizCourseSchedule entity = build(dto, 0);
        entity.setCreateBy(operator);
        entity.setUpdateBy(operator);
        int count=scheduleMapper.insertSchedule(entity);
        if (!dto.isHistorical() && dto.getLessons()!=null) {
            validateLessons(dto);
            ClassTimetable.replace(db,entity.getId(),dto.getLessons());
        }
        return count;
    }

    private void validateLessons(ScheduleSaveDTO dto) {
        int days=dto.getCourseId()==null?1:(int)db.count(
            "select coalesce(training_days,1) from biz_course where id=?",dto.getCourseId());
        ClassTimetable.validate(dto.getLessons(),dto.getStartDate(),dto.getStartTime(),days);
    }

    private void requireHistory()
    {
        if (!SecurityUtils.hasPermi("business:order:history") || !SecurityUtils.hasPermi("business:scope:course"))
            throw new ServiceException("没有补建历史班期的权限", 403);
    }

    private BizCourseSchedule build(ScheduleSaveDTO dto, int occupied)
    {
        if (dto.getCapacity() < occupied) throw new ServiceException("容量不得低于当前占位 " + occupied);
        boolean open = dto.getEnrollmentOpen() == null ? !dto.isHistorical() : dto.getEnrollmentOpen();
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Shanghai"));
        if (dto.isHistorical())
        {
            requireHistory();
            if (dto.getCourseId() == null || courseMapper.lockCourse(dto.getCourseId()) == null)
                throw new ServiceException("请选择历史班期的原课程", 400);
            if (open || dto.getDeadline() != null)
                throw new ServiceException("历史班期不能开放招生或设置报名截止时间", 400);
            if (dto.getStartDate().isAfter(now.toLocalDate()) || (dto.getStartDate().equals(now.toLocalDate())
                    && (dto.getStartTime() == null || dto.getStartTime().isAfter(now.toLocalTime()))))
                throw new ServiceException("请选择已经开班的日期，今天开班需填写实际时刻", 400);
        }
        else
        {
            if (dto.getStartTime() == null)
                throw new ServiceException("请填写开班时刻");
            if (dto.getId() == null) dto.setDeadline(null);
            if (dto.getId() == null && !dto.getStartDate().atTime(dto.getStartTime()).isAfter(now))
                throw new ServiceException("新班期请选择未来的开班时间");
        }
        BizCourseSchedule entity = new BizCourseSchedule();
        entity.setCourseId(dto.getCourseId());
        entity.setScheduleName(dto.getScheduleName().trim());
        entity.setStartDate(dto.getStartDate());
        entity.setStartTime(dto.getStartTime());
        entity.setDeadline(dto.getDeadline());
        entity.setEnrollmentOpen(open);
        entity.setLocation(dto.getLocation().trim());
        entity.setCapacity(dto.getCapacity());
        if (dto.isHistorical())
        {
            entity.setId(dto.getId());
            if (scheduleMapper.hasSameSchedule(entity))
                throw new ServiceException("相同班期已存在，请在开班计划中查找并补录", 409);
            entity.setEnrollStatus(ENROLL_ARCHIVED);
        }
        else entity.setEnrollStatus(CourseConverter.deriveEnrollStatus(occupied, dto.getCapacity(), open ? null : "closed"));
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
            throw new ServiceException("班级有学员或历史订单，无法删除");
    }

    @Override
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public int updateSchedule(ScheduleSaveDTO dto, String operator)
    {
        ClassTimetable.guard(db);
        BizCourseSchedule row = lock(dto.getId());
        if (ENROLL_ARCHIVED.equals(row.getEnrollStatus()) != dto.isHistorical())
            throw new ServiceException("普通班期和历史班期不能相互转换", 409);
        String conflict = "班期名额已更新，请刷新后再保存";
        if (!row.getVersion().equals(dto.getVersion())) throw new ServiceException(conflict);
        if (!Objects.equals(row.getCourseId(), dto.getCourseId()))
            throw new ServiceException("无法更改原班期的课程归属", 409);
        dto.setDeadline(row.getDeadline());
        BizCourseSchedule entity = build(dto, row.getEnrolledCount());
        entity.setId(row.getId());
        entity.setVersion(dto.getVersion());
        entity.setUpdateBy(operator);
        var old=ClassTimetable.load(db,row.getId());
        boolean timeChanged=!Objects.equals(row.getStartDate(),entity.getStartDate()) || !Objects.equals(row.getStartTime(),entity.getStartTime());
        boolean revised=!dto.isHistorical() && dto.getLessons()!=null && !old.equals(dto.getLessons());
        if (!old.isEmpty() && timeChanged && dto.getLessons()==null)
            throw new ServiceException("调整开班时间时请一并更新课表",409);
        if (revised) validateLessons(dto);
        if (!dto.isHistorical() && timeChanged && row.getStartTime()!=null && row.getEnrolledCount()>0
                && ("已开班".equals(row.getUnavailableReason()) || !dto.getStartDate().atTime(dto.getStartTime()).isAfter(LocalDateTime.now(ZoneId.of("Asia/Shanghai")))))
            throw new ServiceException("已有学员的班级不能跨开班时间改期，请复制新班",409);
        scheduleMapper.saveHistory(row.getId(), operator);
        if (scheduleMapper.updateSchedule(entity) != 1) throw new ServiceException(conflict);
        if (revised) {
            ClassTimetable.replace(db,row.getId(),dto.getLessons());
            ClassTimetable.check(db,row.getId());
        }
        if (revised || timeChanged
                || !Objects.equals(row.getLocation(), entity.getLocation()) || !Objects.equals(row.getScheduleName(), entity.getScheduleName()))
            CourseJourney.reschedule(db, row.getId(),entity.getScheduleName()+" · "+entity.getStartDate()+" "+entity.getStartTime()+" · "+entity.getLocation());
        return 1;
    }

    @Override
    @Transactional
    public int deleteSchedules(Long[] ids, String operator)
    {
        if (ids == null || ids.length == 0) throw new ServiceException("请先选择班期");
        for (Long id : ids)
        {
            BizCourseSchedule row = lock(id);
            if (ENROLL_ARCHIVED.equals(row.getEnrollStatus())) requireHistory();
            checkEmpty(row);
        }
        return scheduleMapper.logicDeleteScheduleByIds(ids, operator);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Roster getRoster(Long scheduleId)
    {
        var plan = getAdminScheduleById(scheduleId);
        var students = scheduleMapper.selectScheduleStudents(scheduleId);
        for (var student : students)
        {
            if (student.getBuyerRemark() != null)
                student.setBuyerRemark(TradeData.maskText(student.getBuyerRemark()));
        }
        return new Roster(plan, students);
    }

    @Override
    public List<String> conflicts(Long id, LocalDate date, String location)
    {
        if (date == null || location == null || location.isBlank())
            throw new ServiceException("请选择开班日期并填写地点", 400);
        return scheduleMapper.conflicts(id, date, location.trim());
    }

    /** 地点可能指整座校区，同地点冲突只提示，由教务确认教室。 */
    @Override
    public List<String> roomConflicts(Long id, String location, List<Lesson> lessons) {
        if (lessons == null || lessons.isEmpty() || lessons.get(0) == null)
            throw new ServiceException("请先安排上课时间", 400);
        var first = lessons.get(0);
        ClassTimetable.validate(lessons, first.date(), first.start(), 1);
        var slots = lessons.stream().collect(java.util.stream.Collectors.groupingBy(Lesson::date));
        var candidates = db.list("""
            select s.schedule_name, coalesce(date(l.starts_at),s.start_date) day_key,
                   time_format(l.starts_at,'%H:%i') begins,time_format(l.ends_at,'%H:%i') finishes
              from biz_course_schedule s left join biz_schedule_lesson l on l.schedule_id=s.id
             where s.del_flag='0' and s.id<>? and s.location=? and s.enroll_status<>'archived'
               and coalesce(date(l.starts_at),s.start_date) between ? and ?
             order by day_key,l.starts_at,s.id
            """,id == null ? -1L : id,TradeData.required(location,150,"上课地点"),
                first.date(), lessons.get(lessons.size()-1).date());
        var result = new java.util.LinkedHashSet<String>();
        for (var row : candidates) {
            var day = LocalDate.parse(row.get("dayKey").toString());
            if (!slots.containsKey(day)) continue;
            var name = day + " " + row.get("scheduleName");
            if (row.get("begins") == null) {
                result.add(name + "（待补课表）");
            } else {
                var slot = new Lesson(day, java.time.LocalTime.parse(row.get("begins").toString()),
                    java.time.LocalTime.parse(row.get("finishes").toString()));
                if (slots.get(day).stream().anyMatch(slot::overlaps))
                    result.add(name + " " + slot.start() + "–" + slot.end());
            }
        }
        return List.copyOf(result);
    }
}
