package com.jiance.business.content.service;

import java.util.Map;
import org.springframework.stereotype.Service;
import com.jiance.business.content.converter.ContentConverter;
import com.jiance.business.content.domain.CmsIntroConfig;
import com.jiance.business.content.mapper.CmsIntroConfigMapper;
import com.jiance.common.exception.ServiceException;

/** 小程序原生客服入口。仅在运营人员明确开启后显示。 */
@Service
public class CustomerServiceSettings
{
    private static final String KEY = "miniapp_customer_service";
    private final CmsIntroConfigMapper mapper;

    public CustomerServiceSettings(CmsIntroConfigMapper mapper)
    {
        this.mapper = mapper;
    }

    public Map<String, Boolean> get()
    {
        CmsIntroConfig config = mapper.selectByConfigKey(KEY);
        boolean enabled = config != null
            && Boolean.TRUE.equals(ContentConverter.toIntroVO(config).getContent().get("enabled"));
        return Map.of("enabled", enabled);
    }

    public Map<String, Boolean> save(Map<String, Object> values, String operator)
    {
        if (values == null || values.size() != 1 || !(values.get("enabled") instanceof Boolean enabled))
            throw new ServiceException("请选择是否显示微信客服入口", 400);

        CmsIntroConfig config = new CmsIntroConfig();
        config.setConfigKey(KEY);
        config.setTitle("微信客服入口");
        config.setContentJson(ContentConverter.toJsonString(Map.of("enabled", enabled)));
        config.setCreateBy(operator);
        config.setUpdateBy(operator);
        mapper.saveCustomerService(config);
        return Map.of("enabled", enabled);
    }
}
