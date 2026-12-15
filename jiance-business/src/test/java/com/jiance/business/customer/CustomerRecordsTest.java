package com.jiance.business.customer;

import com.jiance.business.order.TradeData;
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
        var old = new CustomerRecords.Edit("旧资料",List.of(),null,4);
        assertEquals(409,assertThrows(ServiceException.class, () -> records.edit(7L,old,"客服")).getCode());
        records.edit(7L,new CustomerRecords.Edit("学院",List.of(),null,5),"客服");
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
}
