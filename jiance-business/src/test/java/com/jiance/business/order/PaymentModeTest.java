package com.jiance.business.order;

import com.jiance.common.exception.ServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentModeTest {
    private PaymentMode mode(boolean enabled, String... profiles) {
        var env=mock(Environment.class);
        when(env.getActiveProfiles()).thenReturn(profiles);
        return new PaymentMode(env,enabled);
    }

    @Test
    void requiresLocalAndNeverAcceptsProductionAlongsideLocal() {
        assertTrue(mode(true,"druid","local").available());
        assertFalse(mode(false,"local").available());
        assertFalse(mode(true).available());
        assertFalse(mode(true,"druid").available());
        assertFalse(mode(true,"local","prod").available());
        assertFalse(mode(true,"druid","local","prod").local());
        assertTrue(mode(false,"druid","local").local());
    }

    @Test
    void previewAndCreateStopBeforeLoadingOrOccupyingSeats() {
        var db=mock(TradeData.class);
        var service=new CheckoutService(db,null,null,null,mode(true,"prod"));
        assertEquals(410,assertThrows(ServiceException.class,()->service.preview(null)).getCode());
        assertEquals(410,assertThrows(ServiceException.class,()->service.create(null,null)).getCode());
        verifyNoInteractions(db);
    }

    @Test
    void dataScopesAreIndependent() {
        var sales=new TradeScope(false,true,false);
        sales.require("product");
        assertEquals(403,assertThrows(ServiceException.class,()->sales.require("course")).getCode());
        assertEquals(403,assertThrows(ServiceException.class,()->sales.require("visit")).getCode());
        var reception=new TradeScope(false,false,true);
        assertEquals("1=0",reception.orders(""));
        assertEquals("i.kind in ('visit')",reception.inquiries("i."));
    }
}
