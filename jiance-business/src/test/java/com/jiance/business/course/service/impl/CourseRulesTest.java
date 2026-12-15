package com.jiance.business.course.service.impl;

import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.course.domain.BizCourse;
import com.jiance.business.course.domain.BizCourseSchedule;
import com.jiance.business.course.dto.CategorySaveDTO;
import com.jiance.business.course.dto.ScheduleSaveDTO;
import com.jiance.business.course.mapper.BizCourseMapper;
import com.jiance.business.course.mapper.BizCourseScheduleMapper;
import com.jiance.business.course.mapper.CategoryMapper;
import com.jiance.common.exception.ServiceException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseRulesTest
{
    private final BizCourseScheduleMapper schedules = mock(BizCourseScheduleMapper.class);
    private final BizCourseMapper courses = mock(BizCourseMapper.class);
    private final ContentCacheService cache = mock(ContentCacheService.class);
    private final BizCourseScheduleServiceImpl service = new BizCourseScheduleServiceImpl(schedules, courses, cache);

    private ScheduleSaveDTO plan(String status)
    {
        var course = new BizCourse();
        course.setStatus(status);
        when(courses.lockCourse(9L)).thenReturn(course);
        var dto = new ScheduleSaveDTO();
        dto.setCourseId(9L);
        dto.setScheduleName("周末班");
        dto.setLocation("实训室");
        dto.setCapacity(15);
        dto.setStartDate(LocalDate.now(ZoneId.of("Asia/Shanghai")).plusDays(3));
        dto.setStartTime(LocalTime.of(9, 0));
        dto.setDeadline(dto.getStartDate().minusDays(1).atTime(18, 0));
        dto.setEnrollmentOpen(true);
        return dto;
    }

    @Test
    void newScheduleRequiresFutureDateAndOrderedTimes()
    {
        var dto = plan("1");
        dto.setDeadline(dto.getStartDate().atTime(dto.getStartTime()));
        assertThrows(ServiceException.class, () -> service.createSchedule(dto, "editor"));
        dto.setDeadline(null);
        assertThrows(ServiceException.class, () -> service.createSchedule(dto, "editor"));
        dto.setStartDate(dto.getStartDate().minusDays(6));
        dto.setDeadline(dto.getStartDate().minusDays(1).atStartOfDay());
        dto.setEnrollmentOpen(false);
        assertThrows(ServiceException.class, () -> service.createSchedule(dto, "editor"));
        verify(schedules, never()).insertSchedule(any());
    }

    @Test
    void offlineCourseCanPlanButCannotAcceptApplications()
    {
        var dto = plan("0");
        assertThrows(ServiceException.class, () -> service.createSchedule(dto, "editor"));
        dto.setEnrollmentOpen(false);
        service.createSchedule(dto, "editor");
        verify(schedules).insertSchedule(argThat(s -> !s.getEnrollmentOpen()));
    }

    @Test
    void occupiedSeatsAndVersionProtected()
    {
        var dto = plan("1");
        dto.setId(1L);
        dto.setVersion(0);
        var row = new BizCourseSchedule();
        row.setCourseId(9L);
        row.setEnrolledCount(8);
        row.setVersion(1);
        when(schedules.lockSchedule(1L)).thenReturn(row);
        assertThrows(ServiceException.class, () -> service.updateSchedule(dto, "editor"));
        dto.setVersion(1);
        dto.setCapacity(7);
        assertThrows(ServiceException.class, () -> service.updateSchedule(dto, "editor"));
        dto.setCourseId(10L);
        assertThrows(ServiceException.class, () -> service.updateSchedule(dto, "editor"));
        assertThrows(ServiceException.class, () -> service.deleteSchedules(new Long[]{1L}, "editor"));
        verify(schedules, never()).updateSchedule(any());
    }

    @Test
    void categoryNameMustBeUnique()
    {
        var mapper = mock(CategoryMapper.class);
        when(mapper.countSameName("Cloud", null)).thenReturn(1);
        var categories = new CategoryServiceImpl(mapper, cache);
        var duplicate = new CategorySaveDTO(" Cloud ", null, null, "1", null);
        assertThrows(ServiceException.class, () -> categories.save(null, duplicate));
        verify(mapper, never()).insert(any(), any());
    }
}
