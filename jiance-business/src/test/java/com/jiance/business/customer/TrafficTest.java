package com.jiance.business.customer;

import com.jiance.business.customer.TrafficService.Visit;
import com.jiance.business.order.TradeData;
import com.jiance.common.annotation.Log;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TrafficTest {
    private final TradeData db = mock(TradeData.class);
    private final TrafficService service = new TrafficService(db);
    private final MemberSessions sessions = mock(MemberSessions.class);
    private final TrafficController controller = new TrafficController(service,sessions);
    private final String visitor = "a".repeat(32), session = "b".repeat(32);

    @Test
    void anonymousReportUsesOnlyContainerAddressAndWhitelistedPage() {
        var req = mock(HttpServletRequest.class);
        when(req.getRemoteAddr()).thenReturn("203.0.113.7");
        when(req.getHeader("X-Forwarded-For")).thenReturn("192.0.2.18");
        var visit = new Visit(visitor,session,"pages/mine/detail?id=PRIVATE");
        controller.report(visit,req);
        verify(sessions).limit("traffic","203.0.113.7",300);
        verify(sessions).current(req);
        verify(db).update(contains("on duplicate key update"),eq(visitor),eq(visitor+":"+session),
            isNull(),eq("其他入口"),eq("203.0.113.7"),isNull(),isNull(),eq("203.0.113.7"),isNull());
        assertEquals("课程详情",TrafficService.pageName("pages/course/detail"));
    }

    @Test
    void invalidIdsDatesAndKindsAreRejectedBeforeDatabaseWork() {
        for (String bad:Arrays.asList(null,"",visitor+"X","not-an-id","1".repeat(31),"g".repeat(32))) {
            assertThrows(ServiceException.class,() -> service.report(new Visit(bad,session,null),null,"::1"));
            assertThrows(ServiceException.class,() -> service.report(new Visit(visitor,bad,null),null,"::1"));
        }
        assertThrows(ServiceException.class,() -> service.visits("2026-02-30",null,"all",1,10));
        assertThrows(ServiceException.class,() -> service.visits("1970-01-01",null,"all",1,10));
        assertThrows(ServiceException.class,() -> service.visits(null,"2999-12-01","all",1,10));
        assertThrows(ServiceException.class,() -> service.visits(null,null,"all or 1=1",1,10));
        verifyNoInteractions(db);
    }

    @Test
    void masksBothAddressFamiliesIncludingIpv4MappedAddresses() {
        assertEquals("192.0.2.*",TrafficService.maskIp("192.0.2.123"));
        assertEquals("192.0.2.*",TrafficService.maskIp("::ffff:192.0.2.123"));
        assertEquals("2001:db8:85a3:*",TrafficService.maskIp("2001:db8:85a3:1::5"));
        assertEquals("2001:db8:*",TrafficService.maskIp("2001:db8::1"));
        assertEquals("::*",TrafficService.maskIp("::1"));
        assertNull(TrafficService.maskIp(null));
    }

    @Test
    void reportRowsAreMaskedAndVisitorsPartitionWithoutDoubleCounting() {
        var row = new HashMap<String,Object>(Map.of("ip","192.0.2.11"));
        var counts = new HashMap<String,Object>(Map.of("visitors",3L,"memberVisitors",2L,"sessions",7L));
        when(db.one(contains("count(distinct visitor_hash)"),anyString(),anyString())).thenReturn(counts);
        when(db.page(anyString(),anyString(),any(),anyString(),eq(1),eq(10)))
            .thenReturn(AjaxResult.success().put("rows",List.of(row)));
        var result = service.visits(null,null,"guest",1,10);
        assertEquals(1L,counts.get("guestVisitors"));
        assertEquals("192.0.2.*",row.get("ip"));
        assertFalse(result.toString().contains("192.0.2.11"));
    }

    @Test
    void disclosureRequiresAdditionalPermissionAndAuditsWithoutLoggingTheIp() throws Exception {
        var method = TrafficController.class.getMethod("ip",long.class,HttpServletResponse.class);
        String permissions = method.getAnnotation(PreAuthorize.class).value();
        for (String perm:List.of("list","log","ip")) assertTrue(permissions.contains("business:customer:"+perm+"'"));
        Log audit = method.getAnnotation(Log.class);
        assertFalse(audit.isSaveRequestData());
        assertFalse(audit.isSaveResponseData());
        var res = mock(HttpServletResponse.class);
        when(db.one(contains("started_at>"),eq(3L))).thenReturn(Map.of("ip","192.0.2.12"));
        when(db.one(contains("started_at>"),eq(4L))).thenReturn(null);
        assertEquals(Map.of("ip","192.0.2.12"),controller.ip(3L,res).get("data"));
        verify(res).setHeader("Cache-Control","no-store");
        assertEquals(404,assertThrows(ServiceException.class,() -> controller.ip(4L,res)).getCode());
    }
}
