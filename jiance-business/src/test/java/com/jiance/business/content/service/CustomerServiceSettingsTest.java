package com.jiance.business.content.service;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.jiance.business.content.controller.admin.CustomerServiceController;
import com.jiance.business.content.controller.miniapp.MiniContentController;
import com.jiance.business.content.domain.CmsIntroConfig;
import com.jiance.business.content.mapper.CmsIntroConfigMapper;
import com.jiance.common.exception.ServiceException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomerServiceSettingsTest
{
    private final CmsIntroConfigMapper mapper = mock(CmsIntroConfigMapper.class);
    private final CustomerServiceSettings service = new CustomerServiceSettings(mapper);

    @Test
    void defaultsToHiddenAndPublicReadOnlyReturnsARealBoolean()
    {
        var admin = new CustomerServiceController(service, null);
        var mini = new MiniContentController(null, null, null, null, service);
        assertEquals(Map.of("enabled", false), admin.get().get("data"));
        assertEquals(Map.of("enabled", false), mini.customerService().get("data"));
        var config = new CmsIntroConfig();
        when(mapper.selectByConfigKey("miniapp_customer_service")).thenReturn(config);
        config.setContentJson("{\"enabled\":\"true\"}");
        assertEquals(Map.of("enabled", false), mini.customerService().get("data"));
        config.setContentJson("{\"enabled\":true,\"internal\":123}");
        assertEquals(Map.of("enabled", true), mini.customerService().get("data"));
        assertEquals(admin.get().get("data"), mini.customerService().get("data"));
    }

    @Test
    void savesBothStatesUnderOneIndependentKey()
    {
        for (boolean enabled : new boolean[] { true, false }) {
            var expected = Map.of("enabled", enabled);
            assertEquals(expected, service.save(Map.of("enabled", enabled), "editor"));
            var saved = ArgumentCaptor.forClass(CmsIntroConfig.class);
            verify(mapper).saveCustomerService(saved.capture());
            verifyNoMoreInteractions(mapper);
            var config = saved.getValue();
            assertEquals("miniapp_customer_service", config.getConfigKey());
            assertEquals("editor", config.getCreateBy());
            assertEquals("editor", config.getUpdateBy());
            when(mapper.selectByConfigKey("miniapp_customer_service")).thenReturn(config);
            assertEquals(expected, service.get());
            clearInvocations(mapper);
        }
    }

    @Test
    void rejectsMissingExtraAndNonBooleanValuesWithoutWriting()
    {
        var data = new HashMap<String, Object>();
        assertEquals(400, assertThrows(ServiceException.class, () -> service.save(null, "editor")).getCode());
        assertEquals(400, assertThrows(ServiceException.class, () -> service.save(data, "editor")).getCode());
        for (Object invalid : new Object[] { null, "true", "false", 0, 1, Map.of() }) {
            data.put("enabled", invalid);
            assertEquals(400, assertThrows(ServiceException.class, () -> service.save(data, "editor")).getCode());
        }
        data.put("enabled", true);
        data.put("configKey", "company_profile");
        assertEquals(400, assertThrows(ServiceException.class, () -> service.save(data, "editor")).getCode());
        verifyNoInteractions(mapper);
    }
}
