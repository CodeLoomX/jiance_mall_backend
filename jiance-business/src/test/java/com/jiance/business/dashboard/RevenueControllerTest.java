package com.jiance.business.dashboard;

import com.jiance.business.order.PaymentMode;
import com.jiance.business.order.TradeData;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RevenueControllerTest {
    private final TradeData db = mock(TradeData.class);
    private final PaymentMode mode = mock(PaymentMode.class);
    private final RevenueController endpoint = new RevenueController(db, mode);

    @Test
    void invalidYearNeverStartsQuery() {
        assertThrows(ServiceException.class, () -> endpoint.revenue(9999));
        assertThrows(ServiceException.class, () -> endpoint.revenue(1899));
        verifyNoInteractions(db);
    }

    @Test
    void courseScopeAndSimulationExclusionApplyToBothCashFlows() {
        LocalDate from = LocalDate.of(2024, 1, 1), until = from.plusYears(1);
        try (var user = mockStatic(SecurityUtils.class)) {
            user.when(() -> SecurityUtils.hasPermi("business:scope:course")).thenReturn(true);
            user.when(() -> SecurityUtils.hasPermi("business:order:list")).thenReturn(true);
            var response = (Map<?,?>)endpoint.revenue(2024).get("data");
            assertEquals(false, response.get("canSimulate"));
        }
        verify(db).list(argThat(sql -> sql.split("pay_method<>'mock'", -1).length == 3
            && sql.contains("refund_time>=?") && sql.contains("pay_time>=?")
            && sql.split("biz_type in", -1).length == 3 && !sql.contains("'product'")),
            eq(from), eq(until), eq(from), eq(until));
        verify(db).list(contains("trade_member"), eq(from), eq(until));
    }

    @Test
    void rehearsalRequiresOrderPermissionBeforeOfferingMockView() {
        when(mode.rehearsal()).thenReturn(true);
        try (var user = mockStatic(SecurityUtils.class)) {
            user.when(() -> SecurityUtils.hasPermi("business:scope:product")).thenReturn(true);
            var hidden = (Map<?,?>)endpoint.revenue(2024).get("data");
            assertEquals(false, hidden.get("canSimulate"));
            user.when(() -> SecurityUtils.hasPermi("business:order:list")).thenReturn(true);
            var shown = (Map<?,?>)endpoint.revenue(2024).get("data");
            assertEquals(true, shown.get("canSimulate"));
        }
    }
}
