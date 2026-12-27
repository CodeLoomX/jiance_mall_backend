package com.jiance.business.customer;

import com.jiance.business.order.TradeData;
import com.jiance.business.order.TradeScope;
import com.jiance.common.exception.ServiceException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomerRecordsTest {
    @Test
    void tagsKeepFirstOccurrenceAndCanBeCleared() {
        assertEquals(List.of("企业","学员"), CustomerRecords.tags(List.of(" 企业 ","学员","企业")));
        assertEquals(List.of(), CustomerRecords.tags(List.of()));
        assertThrows(ServiceException.class, () -> CustomerRecords.tags(null));
        assertThrows(ServiceException.class, () -> CustomerRecords.tags(List.of(" ")));
        assertThrows(ServiceException.class, () -> CustomerRecords.tags(List.of("多".repeat(21))));
        assertThrows(ServiceException.class, () -> CustomerRecords.tags(List.of("1","2","3","4","5","6","7","8","9")));
    }

    @Test
    void staleOrUnchangedEditDoesNotOverwriteProfile() {
        var db = mock(TradeData.class);
        var records = new CustomerRecords(db,mock(MemberSessions.class));
        when(db.one(anyString(),eq(7L))).thenReturn(Map.of("company","学院","profileVersion",5,"customerTags","[]","remark","甲"));
        var old = new CustomerRecords.Edit("旧资料",List.of(),null,4,null,null);
        assertEquals(409,assertThrows(ServiceException.class, () -> records.edit(7L,old,"客服")).getCode());
        records.edit(7L,new CustomerRecords.Edit("学院",List.of(),null,5,null,null),"客服");
        verify(db,never()).update(anyString(),any(Object[].class));
    }

    @Test
    void memberPagesRejectInternalLogsAndUnknownOrderGroups() {
        var db = mock(TradeData.class);
        var records = new CustomerRecords(db,mock(MemberSessions.class));
        assertEquals(400,assertThrows(ServiceException.class, () -> records.mine(1,"events","all",1,10)).getCode());
        assertEquals(400,assertThrows(ServiceException.class, () -> records.mine(1,"orders","unknown",1,10)).getCode());
        verifyNoInteractions(db);
    }

    @Test
    void historicalEventsMaskOldContactDetailsAndKeepTheResultPage() {
        var db=mock(TradeData.class);
        var records=new CustomerRecords(db,mock(MemberSessions.class));
        var row=new java.util.HashMap<String,Object>();
        row.put("detail","回电 138 0000 0001 或 13900000002");
        var result=com.jiance.common.core.domain.AjaxResult.success().put("rows",List.of(row)).put("total",13);
        when(db.count(anyString(),eq(7L))).thenReturn(1L);
        when(db.page(anyString(),eq("trade_event"),any(),anyString(),eq(2),eq(10))).thenReturn(result);
        try (var scoped=mockStatic(TradeScope.class)) {
            scoped.when(TradeScope::current).thenReturn(new TradeScope(true,true,true));
            assertEquals(13,records.history(7L,"events",2,10).get("total"));
        }
        assertEquals("回电 138****0001 或 139****0002",row.get("detail"));
    }

    @Test
    void receiptsUseOriginalPaymentTimeAndFallBackToCreationInBothHistories() {
        var db=mock(TradeData.class);
        var records=new CustomerRecords(db,mock(MemberSessions.class));
        when(db.count(anyString(),eq(7L))).thenReturn(1L);
        when(db.page(anyString(),startsWith("trade_order"),any(),anyString(),eq(1),eq(10)))
            .thenReturn(com.jiance.common.core.domain.AjaxResult.success());
        try (var scoped=mockStatic(TradeScope.class)) {
            scoped.when(TradeScope::current).thenReturn(new TradeScope(true,false,false));
            records.history(7L,"orders",1,10);
            records.mine(7L,"orders","all",1,10);
        }
        verify(db,times(2)).page(contains("coalesce(p.schedule_name,t.schedule_name)"),contains("left join biz_course_schedule"),
            any(),eq("coalesce(t.pay_time,t.create_time) desc,t.id desc"),eq(1),eq(10));
    }
}
