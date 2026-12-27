package com.jiance.business.customer;

import com.jiance.business.customer.MemberService.Profile;
import com.jiance.business.customer.MemberSessions.Session;
import com.jiance.business.order.TradeData;
import com.jiance.common.exception.ServiceException;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemberServiceTest {
    private final TradeData db=mock(TradeData.class);
    private final MemberSessions sessions=mock(MemberSessions.class);
    private final MemberService members=new MemberService(db,sessions);
    private final Session user=new Session(7L,0);

    @BeforeEach
    void profile() {
        when(db.one(anyString(),eq(7L),eq(0))).thenReturn(Map.of(
            "profileVersion",2,"nickname","星星","avatarUrl","/profile/avatar.jpg","gender","女","company","建策",
            "realName","王老师","phone","13800000001","phoneSource","wechat"));
    }

    @Test
    void contactOnlyUpdateKeepsOtherFieldsAndManualReplacementRevokesVerification() {
        members.save(user,new Profile(2,null,"李老师","138 0000 0002",null,null,null,null));
        verify(db).update(contains("update trade_member"),eq("李老师"),eq("星星"),eq("女"),eq("建策"),
            eq("/profile/avatar.jpg"),eq("manual"),eq(false),eq(true),eq("13800000002"),eq(7L));
        verifyNoInteractions(sessions);
    }

    @Test
    void explicitClearingIsIndependentOfUnchangedWechatNumber() {
        members.save(user,new Profile(2,"",null,null,"","","",null));
        verify(db).update(contains("update trade_member"),eq("王老师"),eq(""),eq(""),eq(""),eq(""),
            eq("wechat"),eq(false),eq(false),eq("13800000001"),eq(7L));
        verifyNoInteractions(sessions);
    }

    @Test
    void authorizedPhoneRequiresMatchingTicketBeforeWriting() {
        var update=new Profile(2,null,null,"13800000002",null,null,null,"ticket");
        doThrow(new ServiceException("授权已失效",400)).doNothing()
            .when(sessions).verifyPhone(user,"ticket","13800000002");
        assertThrows(ServiceException.class,() -> members.save(user,update));
        verify(db,never()).update(anyString(),any(Object[].class));
        members.save(user,update);
        verify(db).update(contains("update trade_member"),eq("王老师"),eq("星星"),eq("女"),eq("建策"),
            eq("/profile/avatar.jpg"),eq("wechat"),eq(true),eq(true),eq("13800000002"),eq(7L));
    }
}
