package com.jiance.business.course.service.impl;

import com.jiance.business.course.domain.BizCourse;
import com.jiance.business.course.domain.BizCourseSchedule;
import com.jiance.business.course.dto.CategorySaveDTO;
import com.jiance.business.course.dto.ScheduleSaveDTO;
import com.jiance.business.course.mapper.BizCourseMapper;
import com.jiance.business.course.mapper.BizCourseScheduleMapper;
import com.jiance.business.course.mapper.CategoryMapper;
import com.jiance.business.course.vo.ScheduleStudentVO;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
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
    private final BizCourseScheduleServiceImpl service = new BizCourseScheduleServiceImpl(schedules, courses, mock(com.jiance.business.order.TradeData.class));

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
    void newClassUsesOnlyFutureTimeAndCapacity()
    {
        var dto = plan("1");
        service.createSchedule(dto, "editor");
        verify(schedules).insertSchedule(argThat(s -> Long.valueOf(9L).equals(s.getCourseId())));
        dto.setCourseId(null);
        assertThrows(ServiceException.class, () -> service.createSchedule(dto, "editor"));
        dto.setMixed(true);
        dto.setDeadline(null);
        dto.setEnrollmentOpen(null);
        service.createSchedule(dto, "editor");
        verify(schedules).insertSchedule(argThat(s -> s.getCourseId() == null && s.getDeadline() == null && s.getEnrollmentOpen()));
        verify(courses).lockCourse(9L);
        dto.setStartTime(null);
        assertThrows(ServiceException.class, () -> service.createSchedule(dto, "editor"));
        dto.setStartTime(LocalTime.NOON);
        dto.setStartDate(dto.getStartDate().minusDays(6));
        assertThrows(ServiceException.class, () -> service.createSchedule(dto, "editor"));
    }

    @Test
    void historicalScheduleIsClosedPermissionCheckedAndNeverInventsMissingTime()
    {
        var dto = plan("0");
        dto.setHistorical(true);
        dto.setStartTime(null);
        dto.setDeadline(null);
        dto.setEnrollmentOpen(false);
        try (var security = mockStatic(SecurityUtils.class))
        {
            assertEquals(403, assertThrows(ServiceException.class, () -> service.createSchedule(dto, "editor")).getCode());
            security.when(() -> SecurityUtils.hasPermi("business:order:history")).thenReturn(true);
            security.when(() -> SecurityUtils.hasPermi("business:scope:course")).thenReturn(true);
            assertEquals(400, assertThrows(ServiceException.class, () -> service.createSchedule(dto, "editor")).getCode());
            dto.setStartDate(dto.getStartDate().minusDays(6));
            dto.setEnrollmentOpen(true);
            assertEquals(400, assertThrows(ServiceException.class, () -> service.createSchedule(dto, "editor")).getCode());
            dto.setEnrollmentOpen(false);
            service.createSchedule(dto, "editor");
            verify(schedules).insertSchedule(argThat(s -> "archived".equals(s.getEnrollStatus())
                && !s.getEnrollmentOpen() && s.getStartTime() == null && s.getDeadline() == null));
            when(schedules.hasSameSchedule(any())).thenReturn(true);
            assertEquals(409, assertThrows(ServiceException.class, () -> service.createSchedule(dto, "editor")).getCode());
        }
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
    void rosterSeparatesPaidStudentsFromMockAndRetainsUnmatchedSeats()
    {
        var plan = new BizCourseSchedule();
        plan.setEnrolledCount(8);
        plan.setMockCount(1);
        var real = new ScheduleStudentVO();
        real.setPayMethod("offline");
        real.setBuyerRemark("联系 13800000001");
        var mock = new ScheduleStudentVO();
        mock.setPayMethod("mock");
        when(schedules.selectScheduleById(5L)).thenReturn(plan);
        when(schedules.selectScheduleStudents(5L)).thenReturn(java.util.List.of(real, mock));
        var roster = service.getRoster(5L);
        assertEquals(1L, roster.registered());
        assertEquals(6L, roster.unmatched());
        assertEquals("联系 138****0001", roster.students().get(0).getBuyerRemark());
    }

    @Test
    void categoryNameMustBeUnique()
    {
        var mapper = mock(CategoryMapper.class);
        when(mapper.countSameName("Cloud", null)).thenReturn(1);
        var categories = new CategoryServiceImpl(mapper, mock(com.jiance.business.content.service.ContentCacheService.class));
        var duplicate = new CategorySaveDTO(" Cloud ", null, null, "1", null);
        assertThrows(ServiceException.class, () -> categories.save(null, duplicate));
        verify(mapper, never()).insert(any(), any());
    }
}
