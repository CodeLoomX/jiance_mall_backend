package com.jiance.business.order;

import com.jiance.business.course.domain.BizCourse;
import com.jiance.business.course.mapper.BizCourseMapper;
import com.jiance.business.customer.Contact;
import com.jiance.business.customer.MemberService;
import com.jiance.business.customer.MemberSessions.Session;
import com.jiance.business.order.CheckoutService.Checkout;
import com.jiance.business.product.ProductService;
import com.jiance.common.exception.ServiceException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CheckoutRulesTest {
    private final TradeData db = mock(TradeData.class);
    private final MemberService members = mock(MemberService.class);
    private final ProductService products = mock(ProductService.class);
    private final BizCourseMapper courses = mock(BizCourseMapper.class);
    private final CheckoutService service = new CheckoutService(db, members, products, courses, mock(PaymentMode.class));
    private final Session user = new Session(1L, 0);
    private final Checkout course = new Checkout("course", 5L, null, 1, null, 2, "王小明", "13800000001", "test-key", null,null,null);
    private final Checkout product = new Checkout("product", 7L, null, 1, null, 2, "王小明", "13800000001", "test-key", null,null,null);

    @Test
    void requireContactAtCheckoutOnly() {
        Contact empty = new Contact(null, null);
        assertThrows(ServiceException.class, empty::requireBoth);
        assertThrows(ServiceException.class, () -> new Contact("微信用户", course.phone()));
        assertThrows(ServiceException.class, () -> new Contact("123", course.phone()));
        assertThrows(ServiceException.class, () -> new Contact("陈明", "025-12345678"));
        assertEquals("13800000001", new Contact("李·明", "138 0000-0001").phone());
        assertEquals("138****0001", TradeData.mask(course.phone()));
    }

    @Test
    void bothOrderTypesMustHaveSavedAndConfirmedContactBeforePayment() {
        when(db.one(anyString(),any(Object[].class))).thenReturn(null);
        for (var item: List.of(course,product)) {
            when(members.profile(user,true)).thenReturn(Map.of("profileVersion",2));
            assertEquals(422,assertThrows(ServiceException.class,() -> service.create(user,item)).getCode());
            when(members.profile(user,true)).thenReturn(Map.of("profileVersion",2,"realName",item.name(),"phone",item.phone()));
            var missingName = new Checkout(item.type(),item.itemId(),null,1,null,2,"",item.phone(),"retry",null,null,null);
            var missingPhone = new Checkout(item.type(),item.itemId(),null,1,null,2,item.name(),"","retry",null,null,null);
            assertEquals(422,assertThrows(ServiceException.class,() -> service.create(user,missingName)).getCode());
            assertEquals(422,assertThrows(ServiceException.class,() -> service.create(user,missingPhone)).getCode());
        }
        verifyNoInteractions(courses,products);
        verify(db,never()).update(anyString(),any(Object[].class));
    }

    @Test
    void staleOrChangedContactCannotCreateOrder() {
        when(db.one(anyString(), eq(1L), eq("test-key"))).thenReturn(null);
        for (var profile : List.of(
            Map.of("profileVersion", 3, "realName", course.name(), "phone", course.phone()),
            Map.of("profileVersion", 2, "realName", "陈明", "phone", course.phone()),
            Map.of("profileVersion", 2, "realName", course.name(), "phone", "13800000002"))) {
            when(members.profile(user, true)).thenReturn(Map.copyOf(profile));
            assertEquals(422, assertThrows(ServiceException.class, () -> service.create(user, course)).getCode());
        }
        verifyNoInteractions(courses);
    }

    @Test
    void retryRecoversOriginalOrderEvenWhenListingChanged() {
        when(db.one(anyString(), eq(1L), eq("test-key"))).thenReturn(Map.of(
            "orderNo", "M-test", "bizType", "course", "courseId", 5L, "scheduleId", 6L));
        assertEquals("M-test", service.create(user, course).get("orderNo"));
        assertEquals(409, assertThrows(ServiceException.class, () -> service.create(user, product)).getCode());
        verifyNoInteractions(courses, products);
    }

    @Test
    void productPriceIsIndependentOfCatalogLabel() {
        when(products.detail(7L, false, false)).thenReturn(Map.of("name", "云电脑", "priceLabel", "¥99/月起",
            "priceFen", 12900, "unit", "份", "onlinePayEnabled", true, "saleVersion", 1, "deliveryDesc", "开通",
            "specs", List.of()));
        assertEquals(12900, service.preview(product).price());
        when(products.detail(7L, false, false)).thenReturn(Map.of("onlinePayEnabled", false));
        assertEquals(410, assertThrows(ServiceException.class, () -> service.preview(product)).getCode());
    }

    @Test
    void checkoutUsesCoursePriceAndVersionWithoutClass() {
        BizCourse item = new BizCourse();
        item.setName("网络实训");
        item.setStatus("1");
        item.setPriceFen(10000);
        item.setCategory("H3C");
        item.setHoursDesc("40课时");
        item.setSaleVersion(1);
        item.setOnlinePayEnabled(true);
        when(courses.selectPublishedCourseById(5L, false)).thenReturn(item);
        assertEquals(10000, service.preview(course).price());
        var oldCheckout = new Checkout("course", 5L, 6L, 1, 3, 2, course.name(), course.phone(), "test-key", null,null,null);
        assertEquals(409, assertThrows(ServiceException.class, () -> service.preview(oldCheckout)).getCode());
        item.setSaleVersion(2);
        assertEquals(409, assertThrows(ServiceException.class, () -> service.preview(course)).getCode());
        item.setOnlinePayEnabled(false);
        assertEquals(410, assertThrows(ServiceException.class, () -> service.preview(course)).getCode());
        item.setStatus("0");
        assertEquals(404, assertThrows(ServiceException.class, () -> service.preview(course)).getCode());
    }
}
