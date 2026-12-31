package com.jiance.business.order;

import com.jiance.business.wechat.WeChatIdentity;
import org.junit.jupiter.api.Test;
import com.jiance.common.exception.ServiceException;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class ScheduleMessengerTest {
    @Test
    void invalidPreferenceRejected() {
        assertEquals("周末",CourseJourney.preference(" 周末 "));
        assertEquals("",CourseJourney.preference(null));
        assertThrows(ServiceException.class,()->CourseJourney.preference("未知时段"));
    }

    @Test
    void emptyTemplateAndLocalModeNeverDispatch() {
        var db=mock(TradeData.class);
        var wx=mock(WeChatIdentity.class);
        var mode=mock(PaymentMode.class);
        when(wx.configured()).thenReturn(true);
        new ScheduleMessenger(db,wx,mode,"","thing1","time2","thing3").sendPending();
        when(mode.local()).thenReturn(true);
        new ScheduleMessenger(db,wx,mode,"template","thing1","time2","thing3").sendPending();
        verifyNoInteractions(db);
    }

    @Test
    void sendOnlyClaimedNotificationsToAssignedMember() throws Exception {
        var db=mock(TradeData.class);
        var wx=mock(WeChatIdentity.class);
        var mode=mock(PaymentMode.class);
        when(mode.rehearsal()).thenReturn(true);
        when(wx.configured()).thenReturn(true);
        when(wx.appId()).thenReturn("app");
        when(db.list(contains("limit 15"))).thenReturn(List.of(Map.of("id",1),Map.of("id",2)));
        when(db.update(contains("tried_at=now()"),eq(2))).thenReturn(1);
        when(db.one(anyString(),eq(2),eq("app"),eq("template"))).thenReturn(Map.of("itemName","课程",
            "startDate","2027-01-02","startTime","09:30:00","location","教室","openid","student","orderNo","M123"));
        var messenger=new ScheduleMessenger(db,wx,mode,"template","thing1","time2","thing3");
        messenger.sendPending();
        verify(wx).sendSchedule(argThat(body->"student".equals(body.get("touser")) && "trial".equals(body.get("miniprogram_state"))
            && "pages/mine/detail?id=M123".equals(body.get("page"))));
        verify(db).update(contains("wx_result"),eq("sent"),eq("0"),eq(2));
    }
}
