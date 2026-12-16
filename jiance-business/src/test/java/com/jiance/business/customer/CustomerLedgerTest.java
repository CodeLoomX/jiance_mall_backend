package com.jiance.business.customer;

import com.jiance.business.order.TradeData;
import com.jiance.business.order.TradeScope;
import com.jiance.common.exception.ServiceException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomerLedgerTest {
    private final TradeData db=mock(TradeData.class);
    private final CustomerLedger ledger=new CustomerLedger(db);

    @Test
    void requiresContactAndReturnsMaskedPhoneOnly() {
        assertThrows(ServiceException.class,()->ledger.create(new CustomerLedger.NewCustomer("张三",null,null,null,null),"员工"));
        when(db.one(contains("where phone=?"),any(Object[].class))).thenReturn(null);
        when(db.count("select last_insert_id()")).thenReturn(82L);
        var row=ledger.create(new CustomerLedger.NewCustomer("张三","13800000001","学院",List.of("学员"),null),"员工");
        assertEquals("offline",row.get("customerSource"));
        assertEquals("138****0001",row.get("phone"));
        assertFalse(row.containsKey("openid"));
        assertEquals("学院",row.get("company"));
        assertEquals(List.of("学员"),row.get("tags"));
        verify(db).event("member",82L,82L,"员工","建立线下档案","");
    }

    @Test
    void duplicateCreationNeverUpdatesExistingCustomer() {
        var request=new CustomerLedger.NewCustomer("王明","13800000001",null,null,null);
        when(db.one(contains("where phone=?"),any(Object[].class))).thenReturn(null);
        when(db.update(contains("insert into trade_member"),any(Object[].class))).thenThrow(new DuplicateKeyException("same"));
        assertEquals(409,assertThrows(ServiceException.class,()->ledger.create(request,"员工")).getCode());
        verify(db,never()).update(contains("update trade_member"),any(Object[].class));
    }

    @Test
    void creatingFromGuestRequiresEvidenceBeforeAnyLookup() {
        assertEquals(400,assertThrows(ServiceException.class,
            () -> ledger.createAndLink("order",22L,"   ","客服")).getCode());
        verifyNoInteractions(db);
    }

    @Test
    void sharedPhoneDoesNotAuthorizeAMerge() {
        when(db.one(anyString(),eq(8L))).thenReturn(Map.of("customerSource","offline","phone","13800000001",
            "realName","王明","profileVersion",3));
        when(db.one(anyString(),eq(2L))).thenReturn(Map.of("customerSource","wechat","phone","13800000001",
            "realName","王华","profileVersion",1));
        var merge=new CustomerLedger.Merge(2L,1,3,"已核实");
        assertEquals(409,assertThrows(ServiceException.class,()->ledger.merge(8L,merge,"客服")).getCode());
        verify(db,never()).update(anyString(),any(Object[].class));
    }

    private static final CustomerLedger.Link LINK=new CustomerLedger.Link(7L,2,"已核对收款单");
    private static final Map<String,Object> CUSTOMER=Map.of("realName","王明","phone","13800000001","profileVersion",2);

    @Test
    void linkingConvertedInquiryMovesOrderAndEventsWithoutCreatingAnotherReceipt() {
        when(db.one(contains("from trade_member"),eq(7L))).thenReturn(CUSTOMER);
        when(db.one(contains("from trade_inquiry"),eq(14L))).thenReturn(Map.of("id",14L,"kind","product",
            "name","王明","phone","13800000001"));
        when(db.one(contains("from trade_order"),eq(14L))).thenReturn(Map.of("id",28L,"sourceInquiryId",14L,
            "bizType","product","payMethod","offline","name","王明","phone","13800000001"));
        when(db.update(contains("set member_id=? where id=? and member_id is null"),eq(7L),anyLong())).thenReturn(1);
        try (var scoped=mockStatic(TradeScope.class)) {
            scoped.when(TradeScope::current).thenReturn(new TradeScope(false,true,false));
            ledger.link("inquiry",14L,LINK,"销售");
        }
        verify(db).update("update trade_order set member_id=? where id=? and member_id is null",7L,28L);
        verify(db).update("update trade_inquiry set member_id=? where id=? and member_id is null",7L,14L);
        verify(db).update(startsWith("update trade_event"),eq(7L),eq("order"),eq(28L));
        verify(db).update(startsWith("update trade_event"),eq(7L),eq("inquiry"),eq(14L));
        verify(db).event("order",28L,7L,"销售","关联客户","客户 #7 · 已核对收款单");
        verify(db).event("inquiry",14L,7L,"销售","关联客户","客户 #7 · 已核对收款单");
        verify(db,never()).update(contains("insert into trade_order"),any(Object[].class));
        verify(db,never()).update(contains("biz_course_schedule"),any(Object[].class));
    }

    @Test
    void staleProfileOrDifferentContactCannotClaimAnOrder() {
        when(db.one(contains("from trade_member"),eq(7L))).thenReturn(CUSTOMER);
        var stale=new CustomerLedger.Link(7L,1,"已核实");
        assertEquals(409,assertThrows(ServiceException.class,()->ledger.link("order",28L,stale,"教务")).getCode());
        verify(db,never()).one(contains("from trade_order"),eq(28L));
        when(db.one(startsWith("select source_inquiry_id"),eq(28L))).thenReturn(Map.of("bizType","course"));
        try (var scoped=mockStatic(TradeScope.class)) {
            scoped.when(TradeScope::current).thenReturn(new TradeScope(true,false,false));
            for (var person:List.of(Map.of("name","王华","phone","13800000001"),Map.of("name","王明","phone","13800000002"))) {
                when(db.one(contains("student_name name"),eq(28L))).thenReturn(Map.of("id",28L,
                    "bizType","course","payMethod","offline","name",person.get("name"),"phone",person.get("phone")));
                assertEquals(409,assertThrows(ServiceException.class,()->ledger.link("order",28L,LINK,"教务")).getCode());
            }
        }
        verify(db,never()).update(anyString(),any(Object[].class));
    }

    @Test
    void claimedOrderDoesNotChangeItsOwnerOrTheOriginalInquiry() {
        when(db.one(contains("from trade_member"),eq(7L))).thenReturn(CUSTOMER);
        when(db.one(startsWith("select source_inquiry_id"),eq(28L))).thenReturn(Map.of("bizType","course","sourceInquiryId",14L));
        when(db.one(contains("from trade_inquiry"),eq(14L))).thenReturn(Map.of("id",14L,"kind","course","name","王明","phone","13800000001"));
        when(db.one(contains("student_name name"),eq(28L))).thenReturn(Map.of("id",28L,"memberId",11L,
            "bizType","course","sourceInquiryId",14L,"payMethod","offline","name","王明","phone","13800000001"));
        try (var scoped=mockStatic(TradeScope.class)) {
            scoped.when(TradeScope::current).thenReturn(new TradeScope(true,true,true));
            assertEquals(409,assertThrows(ServiceException.class,()->ledger.link("order",28L,LINK,"教务")).getCode());
        }
        verify(db,never()).update(anyString(),any(Object[].class));
    }

    @Test
    void mergingPreservesWeChatProfileAndUnifiesHistoryAndTags() {
        when(db.one(anyString(),eq(4L))).thenReturn(Map.of("customerSource","offline","phone","13800000001",
            "realName","王明","profileVersion",3,"company","旧单位","customerTags","[\"课程\",\"线下\"]","remark","线下信息"));
        when(db.one(anyString(),eq(9L))).thenReturn(Map.of("customerSource","wechat","phone","13800000001",
            "realName","王明","profileVersion",1,"company","新单位","customerTags","[\"课程\"]","remark","微信信息"));
        ledger.merge(4L,new CustomerLedger.Merge(9L,1,3,"确认同一人"),"管理员");
        verify(db).update("update trade_order set member_id=? where member_id=?",9L,4L);
        verify(db).update("update trade_inquiry set member_id=? where member_id=?",9L,4L);
        verify(db).update("update trade_event set member_id=? where member_id=?",9L,4L);
        verify(db).update(contains("update trade_member set company="),eq("新单位"),eq("[\"课程\",\"线下\"]"),eq("微信信息\n线下信息"),eq(9L));
        verify(db).update(contains("set merged_into="),eq(9L),eq(4L));
        verify(db).event("member",9L,9L,"管理员","合并线下档案","原客户 #4 → #9 · 确认同一人");
    }
}
