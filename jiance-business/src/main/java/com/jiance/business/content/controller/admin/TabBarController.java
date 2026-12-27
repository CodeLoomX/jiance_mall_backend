package com.jiance.business.content.controller.admin;

import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.jiance.business.content.service.TabBarService;
import com.jiance.common.annotation.Log;
import com.jiance.common.core.controller.BaseController;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.enums.BusinessType;

@RestController
@RequestMapping("/admin/content/tabbar")
public class TabBarController extends BaseController
{
    private final TabBarService tabBar;

    public TabBarController(TabBarService tabBar)
    {
        this.tabBar = tabBar;
    }

    @GetMapping
    @PreAuthorize("@ss.hasPermi('business:content:tabbar:query')")
    public AjaxResult get()
    {
        return success(tabBar.get());
    }

    @PutMapping
    @PreAuthorize("@ss.hasPermi('business:content:tabbar:edit')")
    @Log(title = "底部导航", businessType = BusinessType.UPDATE)
    public AjaxResult save(@RequestBody Map<String, Object> values)
    {
        tabBar.save(values, getUsername());
        return success();
    }
}
