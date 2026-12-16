package com.jiance.business.order;

import com.jiance.business.course.mapper.BizCourseMapper;
import com.jiance.business.course.mapper.BizCourseScheduleMapper;
import com.jiance.business.product.ProductService;
import com.jiance.common.exception.ServiceException;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OfflineOrdersTest {
    private final TradeData db = mock(TradeData.class);
    private final OfflineOrders orders = new OfflineOrders(db,mock(BizCourseMapper.class),
        mock(BizCourseScheduleMapper.class),mock(ProductService.class));

    @Test
    void receivedTimeAllowsHistoryButNotFutureOrInvalidDates() {
        var now=LocalDateTime.of(2026,12,15,9,30);
        assertEquals(now,OfflineOrders.received("",now));
        assertEquals(now.minusDays(1),OfflineOrders.received("2026-12-14 09:30:00",now));
        assertThrows(ServiceException.class,()->OfflineOrders.received("2026-12-15 09:30:01",now));
        assertThrows(ServiceException.class,()->OfflineOrders.received("2026-02-29 08:00:00",now));
    }

    @Test
    void missingOrNonPositiveReceiptIsRejectedBeforeAnyWrite() {
        for (Integer fen: new Integer[]{null,0,-1}) {
            var request=new OfflineOrders.Entry("key","product",4L,null,1,null,null,null,
                "李明","13800000001",fen,null,null,null,false,false,false);
            assertEquals(400,assertThrows(ServiceException.class,()->orders.create(request,"客服")).getCode());
        }
        verifyNoInteractions(db);
    }

    @Test
    void historyRequiresReceiptDateAndNormalRegistrationCannotSkipDelivery() {
        for (boolean historical: new boolean[] {true,false}) {
            var request=new OfflineOrders.Entry("key","product",4L,null,1,null,null,null,
                "李明","13800000001",100,null,null,null,false,historical,true);
            assertEquals(400,assertThrows(ServiceException.class,()->orders.create(request,"客服")).getCode());
        }
        verifyNoInteractions(db);
    }

    @Test
    void matchingRetryReturnsTheSameReceiptWithoutChargingAnotherSeat() {
        when(db.one(contains("where order_no="),anyString())).thenReturn(Map.of(
            "id",30L,"bizType","course","courseId",1L,"scheduleId",20L,"paidFen",150000,
            "payStatus","paid","studentName","李明","studentPhone","13800000001"));
        var request=new OfflineOrders.Entry("key","course",1L,20L,1,3,null,null,
            "李明","13800000001",150000,null,null,null,false,false,false);
        assertEquals(30L,orders.create(request,"客服").get("id"));
        var changed=new OfflineOrders.Entry("key","course",1L,20L,1,3,null,null,
            "李明","13800000001",120000,null,null,null,false,false,false);
        assertEquals(409,assertThrows(ServiceException.class,()->orders.create(changed,"客服")).getCode());
        verify(db,never()).update(anyString(),any(Object[].class));
    }
}
