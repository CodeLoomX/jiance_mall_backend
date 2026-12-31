package com.jiance.business.order;

import com.jiance.business.course.domain.BizCourseSchedule;
import com.jiance.business.course.mapper.BizCourseScheduleMapper;
import com.jiance.business.order.ClassAssignmentService.Assignment;
import com.jiance.common.exception.ServiceException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClassAssignmentTest {
    private final TradeData db = mock(TradeData.class);
    private final BizCourseScheduleMapper schedules = mock(BizCourseScheduleMapper.class);
    private final ClassAssignmentService service = new ClassAssignmentService(db, schedules);
    private final BizCourseSchedule plan = new BizCourseSchedule();
    private final Assignment batch = new Assignment(5L, 1, List.of(9L, 8L));

    @BeforeEach
    void prepare() {
        plan.setId(5L);
        plan.setVersion(1);
        plan.setCapacity(2);
        plan.setEnrolledCount(0);
        when(schedules.lockSchedule(5L)).thenReturn(plan);
    }

    @Test
    void rejectStaleClassAndOverbookingBeforeTouchingOrders() {
        plan.setVersion(2);
        assertThrows(ServiceException.class, () -> service.change(batch, false, "教务"));
        plan.setVersion(1);
        plan.setEnrolledCount(1);
        assertThrows(ServiceException.class, () -> service.change(batch, false, "教务"));
        verify(db,times(2)).count(contains("biz_schedule_guard"));
        verifyNoMoreInteractions(db);
    }

    @Test
    void countOfflineAndMockStudentsSeparatelyAcrossCourses() {
        when(db.one(anyString(), eq(8L))).thenReturn(pending(8L, 1L, "mock"));
        when(db.one(anyString(), eq(9L))).thenReturn(pending(9L, 2L, "offline"));
        when(db.update(anyString(), any(Object[].class))).thenReturn(1);
        service.change(batch, false, "教务");
        verify(db).update(contains("update biz_course_schedule"), eq(1), eq(1), eq(5L), eq(1), eq(1));
    }

    @Test
    void originalSeatsCannotBeConvertedToUnassignedPayments() {
        when(db.one(anyString(), eq(8L))).thenReturn(Map.of("id", 8L, "scheduleId", 5L,
            "orderStatus", "scheduled", "seatStatus", "confirmed"));
        assertThrows(ServiceException.class, () -> service.change(batch, true, "教务"));
        verify(db, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void unrecordedPaymentCannotBeAssigned() {
        when(db.one(anyString(), eq(8L))).thenReturn(Map.of("payStatus", "unrecorded"));
        assertEquals(409, assertThrows(ServiceException.class, () -> service.change(batch, false, "教务")).getCode());
        verify(db, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void wrongCourseCannotBeAssigned() {
        plan.setCourseId(1L);
        when(db.one(anyString(), eq(8L))).thenReturn(pending(8L, 2L, "mock"));
        assertThrows(ServiceException.class, () -> service.change(batch, false, "教务"));
        verify(db, never()).update(anyString(), any(Object[].class));
    }

    private Map<String,Object> pending(long id, long course, String method) {
        return Map.of("id", id, "courseId", course, "orderStatus", "pending_schedule",
            "seatStatus", "none", "payMethod", method, "studentName", "学员" + id, "studentPhone", "1380000000" + id);
    }
}
