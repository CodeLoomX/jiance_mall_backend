package com.jiance.business.order;

import com.jiance.business.customer.MemberController;
import com.jiance.business.wechat.WeChatIdentity;
import com.jiance.common.exception.ServiceException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentModeTest {
    private PaymentMode mode(Boolean enabled, String... profiles) {
        var env=mock(Environment.class);
        when(env.getActiveProfiles()).thenReturn(profiles);
        return new PaymentMode(env,enabled);
    }

    @Test
    void rehearsalMustUseDedicatedStores() {
        var dev = mode(true, "druid", "local");
        var trial = mode(true, "druid", "trial");
        var live = mode(false, "druid");
        dev.checkStore("dev_rehearsal",13);
        trial.checkStore("trial_rehearsal",14);
        live.checkStore("commerce",0);
        assertThrows(IllegalStateException.class, () -> dev.checkStore("commerce",13));
        assertThrows(IllegalStateException.class, () -> trial.checkStore("trial_rehearsal",0));
        assertThrows(IllegalStateException.class, () -> live.checkStore("trial_rehearsal",0));
        assertThrows(IllegalStateException.class, () -> live.checkStore("commerce",13));
    }

    @Test
    void localDefaultsStayLocalAndMixedProfilesAreRejected() {
        assertTrue(mode(null,"local").available());
        assertTrue(mode(true,"druid","local").available());
        assertFalse(mode(false,"local").available());
        assertFalse(mode(true).available());
        assertFalse(mode(true,"druid").available());
        assertFalse(mode(true,"druid","prod").available());
        assertFalse(mode(true,"local","prod").available());
        assertFalse(mode(true,"druid","local","prod").local());
        assertTrue(mode(false,"druid","local").local());
    }

    @Test
    void trialRequiresBothProfilesAndExplicitPaymentOptIn() {
        assertFalse(mode(null,"druid","trial").available());
        assertFalse(mode(false,"druid","trial").available());
        assertFalse(mode(true,"trial").available());
        for (String extra : new String[]{"prod", "local", "test"}) {
            var mixed = mode(true, "druid", "trial", extra);
            assertFalse(mixed.available());
            assertFalse(mixed.local());
        }
        var trial = mode(true, "trial", "druid");
        assertTrue(trial.available());
        assertFalse(trial.local());
        assertDoesNotThrow(trial::requireCheckout);
    }

    @Test
    void springBindsTrialFlagWithoutEnablingLocalLoginEvenOnLoopback() {
        for (String flag : new String[]{null, "false", "true"}) {
            try (var context = new AnnotationConfigApplicationContext()) {
                var env = context.getEnvironment();
                env.setActiveProfiles("druid", "trial");
                var sources = env.getPropertySources();
                sources.remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
                sources.remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
                if (flag != null) {
                    sources.addFirst(new MapPropertySource("test", Map.of("jiance.payment.mock-enabled", flag)));
                }
                sources.addFirst(new MapPropertySource("stores",Map.of("spring.data.redis.database","14")));
                var jdbc=mock(org.springframework.jdbc.core.JdbcTemplate.class);
                when(jdbc.queryForObject("select database()",String.class)).thenReturn("trial_rehearsal");
                context.registerBean(org.springframework.jdbc.core.JdbcTemplate.class, () -> jdbc);
                context.register(PaymentMode.class);
                context.refresh();
                var payment = context.getBean(PaymentMode.class);
                var wechat = mock(WeChatIdentity.class);
                var controller = new MemberController(null, null, wechat, null, null, null, payment);
                var loopback = mock(HttpServletRequest.class);
                when(loopback.getRemoteAddr()).thenReturn("127.0.0.1");
                assertEquals(Map.of("wechat", false, "local", false, "mockPayment", "true".equals(flag)),
                    controller.options(loopback).get("data"));
            }
        }
    }

    @Test
    void previewAndCreateStopBeforeLoadingOrOccupyingSeats() {
        var db=mock(TradeData.class);
        for (var payment : new PaymentMode[]{mode(true, "prod"), mode(null, "druid", "trial")}) {
            var service = new CheckoutService(db, null, null, null, payment);
            assertEquals(410, assertThrows(ServiceException.class, () -> service.preview(null)).getCode());
            assertEquals(410, assertThrows(ServiceException.class, () -> service.create(null, null)).getCode());
        }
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
