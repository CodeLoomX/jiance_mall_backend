package com.jiance.business.content.service;

import com.jiance.business.content.domain.CmsIntroConfig;
import com.jiance.business.content.mapper.CmsIntroConfigMapper;
import com.jiance.common.exception.ServiceException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TabBarServiceTest
{
    private final CmsIntroConfigMapper mapper = mock(CmsIntroConfigMapper.class);
    private final TabBarService service = new TabBarService(mapper);

    @Test
    void defaultsToAllVisibleAndNeverReturnsOtherFields()
    {
        assertEquals(Map.of("course", true, "mall", true, "academy", true), service.get());
        var legacy = new CmsIntroConfig();
        legacy.setContentJson("{\"course\":false,\"home\":false,\"mall\":null,\"other\":42}");
        when(mapper.selectByConfigKey("miniapp_tabbar")).thenReturn(legacy);
        assertEquals(Map.of("course", false, "mall", true, "academy", true), service.get());
    }

    @Test
    void savesAllEightCombinationsUnderOneKey()
    {
        for (int flags = 0; flags < 8; flags++) {
            Map<String, Object> settings = Map.of("course", (flags & 1) != 0,
                "mall", (flags & 2) != 0, "academy", (flags & 4) != 0);
            service.save(settings, "editor");
            var saved = ArgumentCaptor.forClass(CmsIntroConfig.class);
            verify(mapper).saveTabBar(saved.capture());
            var config = saved.getValue();
            assertEquals("miniapp_tabbar", config.getConfigKey());
            assertEquals("editor", config.getCreateBy());
            assertEquals("editor", config.getUpdateBy());
            when(mapper.selectByConfigKey("miniapp_tabbar")).thenReturn(config);
            assertEquals(settings, service.get());
            clearInvocations(mapper);
        }
    }

    @Test
    void rejectsChangesToFixedTabsIncompleteUpdatesAndNonBooleans()
    {
        var data = new HashMap<String, Object>(Map.of("course", true, "mall", false));
        assertThrows(ServiceException.class, () -> service.save(data, "editor"));
        for (Object invalid : new Object[] { null, "false", 0, 1, Map.of() }) {
            data.put("academy", invalid);
            assertThrows(ServiceException.class, () -> service.save(data, "editor"));
        }
        data.put("academy", true);
        for (String extra : new String[] { "home", "mine", "other" }) {
            data.put(extra, false);
            assertEquals(400, assertThrows(ServiceException.class, () -> service.save(data, "editor")).getCode());
            data.remove(extra);
        }
        verifyNoInteractions(mapper);
    }
}
