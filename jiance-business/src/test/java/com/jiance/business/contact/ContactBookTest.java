package com.jiance.business.contact;

import com.jiance.business.order.TradeData;
import com.jiance.business.order.PaymentMode;
import com.jiance.common.exception.ServiceException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ContactBookTest {
    private final TradeData db = mock(TradeData.class);
    private final PaymentMode payment = mock(PaymentMode.class);
    private final ContactBook book = new ContactBook(db,payment);

    @Test
    void publishedItemsNeedAnAdvisorWheneverCheckoutIsUnavailable() {
        when(db.one(anyString(),any(Object[].class))).thenReturn(null);
        when(payment.available()).thenReturn(false);
        assertThrows(ServiceException.class, () -> book.checkForSale(null,true));
        assertThrows(ServiceException.class, () -> book.checkForSale(null,false));
        when(db.one(contains("company_profile"))).thenReturn(Map.of("id", 3L));
        assertDoesNotThrow(() -> book.checkForSale(null,true));
        when(payment.available()).thenReturn(true);
        when(db.one(contains("company_profile"))).thenReturn(null);
        assertDoesNotThrow(() -> book.checkForSale(null,true));
        assertThrows(ServiceException.class, () -> book.checkForSale(null,false));
        assertThrows(ServiceException.class, () -> book.checkForSale(8L,true));
    }

    @Test
    void requiresARealChannel() {
        assertThrows(ServiceException.class, () -> book.save(
            new ContactBook.Entry(null,null,"教务",""," ",""),"admin"));
        assertThrows(ServiceException.class, () -> book.save(
            new ContactBook.Entry(null,null,"教务","123","",""),"admin"));
        verifyNoInteractions(db);
    }

    @Test
    void cannotAssignDeletedContactEvenInDraft() {
        when(db.one(anyString(),any(Object[].class))).thenReturn(null);
        assertDoesNotThrow(() -> book.check(null,false));
        assertThrows(ServiceException.class, () -> book.check(null,true));
        assertThrows(ServiceException.class, () -> book.check(8L,false));
    }

    @Test
    void mapsCurrentContactForCompanyAndPreservesSummary() {
        when(db.one(anyString(),eq(3L))).thenReturn(Map.of("name","客服","phone","025-86208368",
            "wechat","support","qrcodeUrl","/profile/upload/code.png"));
        var data = new HashMap<String,Object>(Map.of("contactId",3,"hotline","old","summary","简介"));
        book.fillCompany(data);
        assertEquals("客服",data.get("advisorName"));
        assertEquals("02586208368",data.get("dialNumber"));
        assertEquals("support",data.get("wechat"));
        assertEquals("简介",data.get("summary"));
    }
}
