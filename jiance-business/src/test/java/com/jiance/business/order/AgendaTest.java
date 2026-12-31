package com.jiance.business.order;

import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AgendaTest {
    private final TradeData db = mock(TradeData.class);
    private final TradeAdminController admin = new TradeAdminController(db, null, null, null, null);

    @Test
    void classCalendarDoesNotRevealVisitsWithoutVisitScope() {
        try (var user = mockStatic(SecurityUtils.class)) {
            user.when(() -> SecurityUtils.hasPermi("business:course:schedule:list")).thenReturn(true);
            user.when(() -> SecurityUtils.hasPermi("business:order:list")).thenReturn(true);
            admin.agenda("2027-01");
        }
        var start = java.time.LocalDate.of(2027,1,1);
        var end = start.plusMonths(1);
        verify(db).list(contains("biz_schedule_lesson"),eq(start),eq(end),eq(start),eq(end));
        verifyNoMoreInteractions(db);
    }

    @Test
    void receptionOnlyGetsVisits() {
        try (var user = mockStatic(SecurityUtils.class)) {
            user.when(() -> SecurityUtils.hasPermi("business:order:list")).thenReturn(true);
            user.when(() -> SecurityUtils.hasPermi("business:scope:visit")).thenReturn(true);
            admin.agenda("2027-02");
        }
        verify(db).list(contains("trade_inquiry"),any(),any());
        verifyNoMoreInteractions(db);
    }

    @Test
    void invalidMonthDoesNotTriggerUnboundedQuery() {
        assertThrows(ServiceException.class, () -> admin.agenda("2027-13"));
        verifyNoInteractions(db);
    }
}
