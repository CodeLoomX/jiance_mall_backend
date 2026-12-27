package com.jiance.business.order;

import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderReminderTest {
    private final TradeData db = mock(TradeData.class);
    private final TradeAdminController admin = new TradeAdminController(db, null, null, null, null);
    private final TradeScope courses = new TradeScope(true, false, false);

    @Test
    void reminderUsesContactFilterAndOnlyIncludesAuthorizedOrders() {
        var totals = Map.<String,Object>of("total", 2L, "mockCount", 1L, "latestId", 8L, "dueCount", 1L);
        when(db.one(anyString())).thenReturn(totals);
        try (var scope = mockStatic(TradeScope.class)) {
            scope.when(TradeScope::current).thenReturn(courses);
            assertEquals(totals, admin.contactReminder().get("data"));
        }
        verify(db).one(endsWith(TradeTasks.followJoin("order") +
            "where t.del_flag='0' and t.biz_type in ('course') and " + TradeTasks.ORDER_CONTACT));
    }

    @Test
    void recordingContactDoesNotCompleteOrRescheduleOrder() {
        when(db.one(contains("for update"), eq(3L))).thenReturn(Map.of(
            "bizType", "course", "orderStatus", "scheduled", "payStatus", "paid", "memberId", 9L));
        try (var scope = mockStatic(TradeScope.class); var user = mockStatic(SecurityUtils.class)) {
            scope.when(TradeScope::current).thenReturn(courses);
            user.when(SecurityUtils::getUsername).thenReturn("教务");
            admin.follow("order", 3, new TradeAdminController.Action("已确认上课时间", null, null));
            assertEquals(400, assertThrows(ServiceException.class, () -> admin.follow("order", 3,
                new TradeAdminController.Action("预约回访", null, "2000-01-01 00:00:00"))).getCode());
        }
        verify(db).event("order", 3L, 9L, "教务", "联系跟进", "已确认上课时间", null);
        verify(db, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void refundInProgressCannotBeClearedAsContacted() {
        when(db.one(contains("for update"), eq(3L))).thenReturn(Map.of(
            "bizType", "course", "orderStatus", "scheduled", "payStatus", "refunding"));
        try (var scope = mockStatic(TradeScope.class)) {
            scope.when(TradeScope::current).thenReturn(courses);
            assertEquals(409, assertThrows(ServiceException.class, () -> admin.follow("order", 3,
                new TradeAdminController.Action("已联系", null, null))).getCode());
        }
        verify(db, never()).event(anyString(), anyLong(), any(), any(), any(), any(), any());
    }
}
