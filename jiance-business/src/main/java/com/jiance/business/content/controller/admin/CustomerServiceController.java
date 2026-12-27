package com.jiance.business.content.controller.admin;

import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.jiance.business.content.service.CustomerServiceSettings;
import com.jiance.business.wechat.WeChatIdentity;
import com.jiance.common.annotation.Log;
import com.jiance.common.core.controller.BaseController;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.enums.BusinessType;

@RestController
@RequestMapping("/admin/content/customer-service")
public class CustomerServiceController extends BaseController
{
    private final CustomerServiceSettings settings;
    private final WeChatIdentity wechat;

    public CustomerServiceController(CustomerServiceSettings settings, WeChatIdentity wechat)
    {
        this.settings = settings;
        this.wechat = wechat;
    }

    @GetMapping
    @PreAuthorize("@ss.hasPermi('business:contact:list')")
    public AjaxResult get()
    {
        return success(settings.get());
    }

    @GetMapping("/accounts")
    @PreAuthorize("@ss.hasPermi('business:contact:list')")
    public AjaxResult accounts()
    {
        return success(wechat.customerServiceAccounts());
    }

    @PutMapping
    @PreAuthorize("@ss.hasPermi('business:contact:edit')")
    @Log(title = "微信客服入口", businessType = BusinessType.UPDATE, isSaveRequestData = false)
    public AjaxResult save(@RequestBody Map<String, Object> values)
    {
        return success(settings.save(values, getUsername()));
    }
}
