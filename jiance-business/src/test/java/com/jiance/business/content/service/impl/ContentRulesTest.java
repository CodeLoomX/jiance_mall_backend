package com.jiance.business.content.service.impl;

import com.jiance.business.content.domain.CmsNotice;
import com.jiance.business.content.domain.CmsNoticeCategory;
import com.jiance.business.content.mapper.CmsNoticeCategoryMapper;
import com.jiance.business.content.mapper.CmsNoticeMapper;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.common.exception.ServiceException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ContentRulesTest
{
    @Test
    void keepsDialNumberAndPreservesUnknownFields()
    {
        for (String phone : List.of("025-86208368", "13812345678", "400-123-4567", "800-123-4567"))
        {
            Map<String, Object> result = IntroFields.merge(true, Map.of("legacy", 1), Map.of("hotline", phone));
            assertEquals(phone.replace("-", ""), result.get("dialNumber"));
            assertEquals(1, result.get("legacy"));
        }
        for (String phone : List.of("abc", "123456", "025-86208368转1", ""))
        {
            assertThrows(ServiceException.class, () -> IntroFields.merge(true, Map.of(), Map.of("hotline", phone)));
        }
        assertEquals("", IntroFields.merge(true, Map.of("wechat", "support"), Map.of("hotline", "")).get("dialNumber"));
    }

    @Test
    void storesReferenceWithoutStaleCompanyChannels()
    {
        var old = Map.<String,Object>of("hotline","025-86208368","dialNumber","02586208368",
            "wechat","old","qrcodeUrl","/profile/upload/old.png","extension",42);
        var data = IntroFields.merge(true,old,Map.of("contactId",5,"hotline","outdated"));
        assertEquals(5,data.get("contactId"));
        assertEquals(42,data.get("extension"));
        for (String key : List.of("hotline","dialNumber","wechat","qrcodeUrl")) assertFalse(data.containsKey(key));
    }

    @Test
    void adjacentPeriodsAllowedButOverlapsRejected()
    {
        var morning = Map.of("day", 1, "start", "09:00", "end", "12:00");
        var afternoon = Map.of("day", 1, "start", "12:00", "end", "16:00");
        Map<String, Object> existing = Map.of("wechat", "support");
        var result = IntroFields.merge(true, existing, Map.of("serviceHours", List.of(afternoon, morning)));
        assertEquals("周一 09:00-12:00、12:00-16:00", result.get("workHours"));
        assertThrows(ServiceException.class, () -> IntroFields.merge(true, existing,
            Map.of("serviceHours", List.of(morning, morning))));
        assertEquals("", IntroFields.merge(true, result, Map.of("serviceHours", List.of())).get("workHours"));
    }

    @Test
    void stoppedCategoryCannotPublishFromList()
    {
        var notices = mock(CmsNoticeMapper.class);
        var categories = mock(CmsNoticeCategoryMapper.class);
        var service = new ContentNoticeServiceImpl(notices, categories, mock(ContentCacheService.class));
        var notice = new CmsNotice();
        notice.setCategory("news");
        var category = new CmsNoticeCategory();
        category.setStatus("0");
        when(notices.lockNotice(1L)).thenReturn(notice);
        when(categories.selectByCode("news")).thenReturn(category);
        assertThrows(ServiceException.class, () -> service.changeNoticeStatus(1L, "1", "editor"));
        verify(notices, never()).updateNoticeStatus(anyLong(), any(), any(), any());
    }
}
