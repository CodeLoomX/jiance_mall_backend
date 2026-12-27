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
    void academyIgnoresRetiredStatsAndKeepsFormattedText()
    {
        var stored = Map.<String,Object>of("plannedCourseCount",20,"storageQuotaGb",20,"extension",42);
        String overview = "## 学院概况\n**工程实训**";
        var data = IntroFields.merge(false,stored,Map.of("plannedCourseCount",5,"overview",overview));
        assertFalse(data.containsKey("plannedCourseCount"));
        assertFalse(data.containsKey("storageQuotaGb"));
        assertEquals(42,data.get("extension"));
        assertEquals(overview,data.get("overview"));
    }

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
    void companyPointTracksTheOfficeAddress()
    {
        var existing = Map.<String,Object>of("contactId", 5, "address", "佳汇大厦");
        var result = IntroFields.merge(true, existing, Map.of("mapPoint", "118.787944， 32.050165"));
        assertEquals("118.787944,32.050165", result.get("mapPoint"));
        assertEquals(result.get("mapPoint"), IntroFields.merge(true, result, Map.of("summary", "简介")).get("mapPoint"));
        assertFalse(IntroFields.merge(true, result, Map.of("address", "新地址")).containsKey("mapPoint"));
        assertFalse(IntroFields.merge(true, result, Map.of("mapPoint", "")).containsKey("mapPoint"));
        for (String point : List.of("32,118", "181,30", "NaN,30", "0,0", "118,"))
            assertThrows(ServiceException.class, () -> IntroFields.merge(true, existing, Map.of("mapPoint", point)));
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
