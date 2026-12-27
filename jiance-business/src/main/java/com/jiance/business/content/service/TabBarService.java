package com.jiance.business.content.service;

import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import com.jiance.business.content.converter.ContentConverter;
import com.jiance.business.content.domain.CmsIntroConfig;
import com.jiance.business.content.mapper.CmsIntroConfigMapper;
import com.jiance.common.exception.ServiceException;

/** 只维护三个可选入口。首页和我的由客户端固定显示。 */
@Service
public class TabBarService
{
    private static final String KEY = "miniapp_tabbar";
    private static final Set<String> TABS = Set.of("course", "mall", "academy");
    private final CmsIntroConfigMapper mapper;

    public TabBarService(CmsIntroConfigMapper mapper)
    {
        this.mapper = mapper;
    }

    public Map<String, Boolean> get()
    {
        CmsIntroConfig config = mapper.selectByConfigKey(KEY);
        Map<String, Object> values = config == null ? Map.of() : ContentConverter.toIntroVO(config).getContent();
        return Map.of("course", !Boolean.FALSE.equals(values.get("course")),
                      "mall", !Boolean.FALSE.equals(values.get("mall")),
                      "academy", !Boolean.FALSE.equals(values.get("academy")));
    }

    public void save(Map<String, Object> values, String operator)
    {
        if (values == null || !TABS.equals(values.keySet()) || !values.values().stream().allMatch(Boolean.class::isInstance))
            throw new ServiceException("请为认证课程、产品商城和工匠学院分别设置显示或隐藏", 400);

        CmsIntroConfig config = new CmsIntroConfig();
        config.setConfigKey(KEY);
        config.setTitle("底部导航");
        config.setContentJson(ContentConverter.toJsonString(values));
        config.setCreateBy(operator);
        config.setUpdateBy(operator);
        mapper.saveTabBar(config);
    }
}
