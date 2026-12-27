package com.jiance.business.order;

import com.jiance.business.course.mapper.BizCourseMapper;
import com.jiance.business.course.mapper.BizCourseScheduleMapper;
import com.jiance.business.product.ProductService;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OfflineOrdersTest {
    private final TradeData db = mock(TradeData.class);
    private final ProductService products = mock(ProductService.class);
    private final OfflineOrders orders = new OfflineOrders(db,mock(BizCourseMapper.class),
        mock(BizCourseScheduleMapper.class),products);
    private final TradeScope sales = new TradeScope(false,true,false);
    private final OfflineOrders.Receipt receipt = new OfflineOrders.Receipt(15005,"2026-01-03 09:30:00");

    private OfflineOrders.Entry blankOrder(boolean historical) {
        return new OfflineOrders.Entry("key","product",4L,null,1,null,null,null,
            "李明","13800000001",null,null,null,null,false,historical,historical);
    }

    private Map<String,Object> offline(String status,String payStatus,boolean historical) {
        return Map.of("bizType","product","payMethod","offline","payStatus",payStatus,
            "orderStatus",status,"historical",historical,"memberId",18L);
    }

    @Test
    void receivedTimeAllowsHistoryButNotFutureOrInvalidDates() {
        var now=LocalDateTime.of(2026,12,15,9,30);
        assertEquals(now,OfflineOrders.received("",now));
        assertEquals(now.minusDays(1),OfflineOrders.received("2026-12-14 09:30:00",now));
        assertThrows(ServiceException.class,()->OfflineOrders.received("2026-12-15 09:30:01",now));
        assertThrows(ServiceException.class,()->OfflineOrders.received("2026-02-29 08:00:00",now));
    }

    @Test
    void nonPositiveReceiptIsRejectedBeforeAnyWrite() {
        for (Integer fen: new Integer[]{0,-1}) {
            var request=new OfflineOrders.Entry("key","product",4L,null,1,null,null,null,
                "李明","13800000001",fen,null,null,null,false,false,false);
            assertEquals(400,assertThrows(ServiceException.class,()->orders.create(request,"客服")).getCode());
        }
        verifyNoInteractions(db);
    }

    @Test
    void normalAndHistoricalOrdersCanBeCreatedWithoutAmountOrReceiptDate() {
        when(db.one(contains("where order_no="),anyString())).thenReturn(null);
        when(products.detail(eq(4L),anyBoolean(),eq(true))).thenReturn(Map.of("name","实训套件","saleVersion",1));
        for (boolean history : new boolean[]{false,true}) {
            orders.create(blankOrder(history),"客服");
            var args=ArgumentCaptor.forClass(Object[].class);
            verify(db).update(contains("insert into trade_order"),args.capture());
            Object[] values=args.getValue();
            assertEquals(28,values.length);
            assertEquals(0,values[20]);
            assertEquals(0,values[21]);
            assertEquals("unrecorded",values[22]);
            assertEquals(history?"completed":"pending_delivery",values[23]);
            assertNull(values[26]);
            assertEquals(history,values[27]);
            clearInvocations(db);
        }
    }

    @Test
    void blankRetryDoesNotCreateAnotherOrderOrFillAnExistingAmount() {
        when(db.one(contains("where order_no="),anyString())).thenReturn(Map.of(
            "id",30L,"bizType","product","productId",4L,"paidFen",0,"payMethod","offline",
            "payStatus","unrecorded","studentName","李明","studentPhone","13800000001"));
        assertEquals(30L,orders.create(blankOrder(false),"客服").get("id"));
        var paid=new OfflineOrders.Entry("key","product",4L,null,1,null,null,null,
            "李明","13800000001",100,null,null,null,false,false,false);
        assertEquals(409,assertThrows(ServiceException.class,()->orders.create(paid,"客服")).getCode());
        verify(db,never()).update(anyString(),any(Object[].class));
    }

    @Test
    void recordOnceOnCompletedOrderDoesNotTriggerDeliveryOrSeatChanges() {
        when(db.one(contains("for update"),eq(5L))).thenReturn(offline("completed","unrecorded",false));
        when(db.update(contains("and pay_status='unrecorded'"),any(Object[].class))).thenReturn(1,0);
        try (var scope=mockStatic(TradeScope.class)) {
            scope.when(TradeScope::current).thenReturn(sales);
            orders.recordAmount(5L,receipt,"财务");
            assertEquals(409,assertThrows(ServiceException.class,()->orders.recordAmount(5L,receipt,"财务")).getCode());
        }
        verify(db,times(2)).update(contains("set amount_fen=?,paid_fen=?,pay_status='paid',pay_time=?"),
            eq(15005),eq(15005),eq(LocalDateTime.of(2026,1,3,9,30)),eq(5L));
        verify(db).event(eq("order"),eq(5L),eq(18L),eq("财务"),eq("补录实收金额"),contains("150.05 元"));
        verify(db,never()).update(contains("order_status="),any(Object[].class));
        verify(db,never()).update(contains("biz_course_schedule"),any(Object[].class));
    }

    @Test
    void historicalReceiptChecksScopePermissionAmountAndPaymentTime() {
        when(db.one(contains("for update"),eq(5L))).thenReturn(offline("completed","unrecorded",true));
        when(db.update(contains("and pay_status='unrecorded'"),any(Object[].class))).thenReturn(1);
        try (var scope=mockStatic(TradeScope.class); var user=mockStatic(SecurityUtils.class)) {
            scope.when(TradeScope::current).thenReturn(new TradeScope(true,false,false));
            assertEquals(403,assertThrows(ServiceException.class,()->orders.recordAmount(5L,receipt,"财务")).getCode());
            scope.when(TradeScope::current).thenReturn(sales);
            assertEquals(403,assertThrows(ServiceException.class,()->orders.recordAmount(5L,receipt,"财务")).getCode());
            user.when(()->SecurityUtils.hasPermi("business:order:history")).thenReturn(true);
            for (var invalid : List.of(new OfflineOrders.Receipt(null,null),new OfflineOrders.Receipt(0,receipt.receivedAt()),
                    new OfflineOrders.Receipt(-1,receipt.receivedAt()),new OfflineOrders.Receipt(100,null),
                    new OfflineOrders.Receipt(100,"2999-01-02 00:00:00"))) {
                assertEquals(400,assertThrows(ServiceException.class,()->orders.recordAmount(5L,invalid,"财务")).getCode());
            }
            verify(db,never()).update(anyString(),any(Object[].class));
            orders.recordAmount(5L,receipt,"财务");
            verify(db).update(contains("pay_time=?"),any(Object[].class));
        }
    }

    @Test
    void onlyActiveUnrecordedOfflineOrdersAllowAmountEntry() {
        try (var scope=mockStatic(TradeScope.class)) {
            scope.when(TradeScope::current).thenReturn(sales);
            for (var row : List.of(offline("pending_delivery","paid",false),offline("voided","voided",false),
                    offline("refunded","refunded",false),offline("closed","unrecorded",false),
                    Map.<String,Object>of("bizType","product","payMethod","mock","payStatus","unrecorded"))) {
                when(db.one(contains("for update"),eq(5L))).thenReturn(row);
                assertEquals(409,assertThrows(ServiceException.class,()->orders.recordAmount(5L,receipt,"财务")).getCode());
            }
            verify(db,never()).update(anyString(),any(Object[].class));
        }
    }

    @Test
    void missingAmountAllowsVoidOrDeliveryButNotRefund() {
        var row=offline("pending_delivery","unrecorded",false);
        when(db.one(anyString(),eq(5L))).thenReturn(row);
        try (var scope=mockStatic(TradeScope.class)) {
            scope.when(TradeScope::current).thenReturn(sales);
            assertEquals(409,assertThrows(ServiceException.class,()->orders.close(5L,"已退款","财务",true)).getCode());
            verify(db,never()).update(anyString(),any(Object[].class));
            orders.close(5L,"登记有误","财务",false);
            verify(db).update(contains("pay_status='voided'"),eq(5L));
            new OrderService(db).handle(5L,"complete","已交付","客服");
            verify(db).update(contains("set order_status=?"),eq("completed"),eq("已交付"),eq("已交付"),eq(5L));
        }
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
