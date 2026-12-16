package com.jiance.business.inquiry;

import com.jiance.business.order.TradeData;
import com.jiance.common.exception.ServiceException;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VisitServiceTest {
    private final TradeData db=mock(TradeData.class);
    private final VisitService visits=new VisitService(db);

    @Test
    void requiresValidFutureAppointment() {
        var now=LocalDateTime.of(2026,12,15,16,0);
        assertEquals(now.plusHours(1),VisitService.appointment("2026-12-15 17:00:00",now));
        assertThrows(ServiceException.class,()->VisitService.appointment("2026-12-15 15:59:59",now));
        assertThrows(ServiceException.class,()->VisitService.appointment("2027-02-29 10:00:00",now));
    }

    @Test
    void rejectsOutdatedAndTerminalVisits() {
        for (String state: new String[]{"arrived","cancelled","closed","confirmed"}) {
            when(db.one(anyString(),eq(1L))).thenReturn(Map.of("visitVersion",2,"status",state));
            var request=new VisitService.Arrangement("cancelled","confirmed".equals(state)?1:2,null,null,null,"取消");
            assertEquals(409,assertThrows(ServiceException.class,()->visits.arrange(1L,request,"教务")).getCode());
        }
        verify(db,never()).update(anyString(),any(Object[].class));
    }

    @Test
    void cancellationRequiresLatestArrangement() {
        when(db.one(anyString(),eq(1L),eq(2L))).thenReturn(Map.of("visitVersion",2,"kind","visit","status","confirmed"));
        assertEquals(409,assertThrows(ServiceException.class,()->visits.cancel(2,1,null)).getCode());
        assertEquals(409,assertThrows(ServiceException.class,()->visits.cancel(2,1,1)).getCode());
        visits.cancel(2,1,2);
        verify(db).update(contains("status='cancelled'"),eq(1L));
        verify(db).event("inquiry",1L,2L,"本人","取消预约","");
    }
}
