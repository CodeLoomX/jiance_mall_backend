package com.jiance.business.content.controller.admin;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.jiance.business.content.dto.IntroSaveDTO;
import com.jiance.business.content.service.ContentIntroService;
import com.jiance.common.annotation.Log;
import com.jiance.common.core.controller.BaseController;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.enums.BusinessType;

/**
 * 企业简介与南京工匠学院介绍管理端接口
 */
@RestController
@RequestMapping("/admin/content/intro")
public class ContentIntroController extends BaseController
{
    private final ContentIntroService introService;

    public ContentIntroController(ContentIntroService introService)
    {
        this.introService = introService;
    }

    /** 按配置键查询介绍配置（company_profile / craftsman_academy） */
    @PreAuthorize("(#p0 == 'company_profile' and @ss.hasPermi('business:content:intro:query')) " +
        "or (#p0 == 'craftsman_academy' and @ss.hasPermi('business:content:academy:query'))")
    @GetMapping("/{key}")
    public AjaxResult getInfo(@PathVariable("key") String key)
    {
        return success(introService.getIntroByKey(key));
    }

    /** 保存介绍配置 */
    @PreAuthorize("(#p0 == 'company_profile' and @ss.hasPermi('business:content:intro:edit')) " +
        "or (#p0 == 'craftsman_academy' and @ss.hasPermi('business:content:academy:edit'))")
    @Log(title = "介绍管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{key}")
    public AjaxResult save(@PathVariable("key") String key, @Validated @RequestBody IntroSaveDTO dto)
    {
        return toAjax(introService.saveIntro(key, dto, getUsername()));
    }
}
