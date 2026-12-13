package com.jiance.business.content.controller.admin;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.jiance.business.content.domain.CmsBanner;
import com.jiance.business.content.dto.BannerQueryDTO;
import com.jiance.business.content.dto.BannerSaveDTO;
import com.jiance.business.content.dto.BannerStatusDTO;
import com.jiance.business.content.service.ContentBannerService;
import com.jiance.common.annotation.Log;
import com.jiance.common.core.controller.BaseController;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.core.page.TableDataInfo;
import com.jiance.common.enums.BusinessType;

/**
 * 滚动栏（轮播图）管理端接口
 */
@RestController
@RequestMapping("/admin/content/banner")
public class ContentBannerController extends BaseController
{
    private final ContentBannerService bannerService;

    public ContentBannerController(ContentBannerService bannerService)
    {
        this.bannerService = bannerService;
    }

    /** 分页查询轮播列表 */
    @PreAuthorize("@ss.hasPermi('business:content:banner:list')")
    @GetMapping("/list")
    public TableDataInfo list(BannerQueryDTO query)
    {
        startPage();
        List<CmsBanner> list = bannerService.listBanners(query);
        return getDataTable(list);
    }

    /** 查询轮播详情 */
    @PreAuthorize("@ss.hasPermi('business:content:banner:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(bannerService.getBannerById(id));
    }

    /** 新增轮播 */
    @PreAuthorize("@ss.hasPermi('business:content:banner:add')")
    @Log(title = "滚动栏管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody BannerSaveDTO dto)
    {
        return toAjax(bannerService.createBanner(dto, getUsername()));
    }

    /** 修改轮播 */
    @PreAuthorize("@ss.hasPermi('business:content:banner:edit')")
    @Log(title = "滚动栏管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody BannerSaveDTO dto)
    {
        return toAjax(bannerService.updateBanner(dto, getUsername()));
    }

    /** 启停轮播 */
    @PreAuthorize("@ss.hasPermi('business:content:banner:edit')")
    @Log(title = "滚动栏管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status")
    public AjaxResult changeStatus(@PathVariable Long id, @Validated @RequestBody BannerStatusDTO dto)
    {
        return toAjax(bannerService.changeBannerStatus(id, dto.getStatus(), getUsername()));
    }

    /** 批量删除轮播 */
    @PreAuthorize("@ss.hasPermi('business:content:banner:remove')")
    @Log(title = "滚动栏管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(bannerService.deleteBanners(ids, getUsername()));
    }

    @PreAuthorize("@ss.hasPermi('business:content:banner:list')")
    @GetMapping("/stats")
    public AjaxResult stats()
    {
        return success(bannerService.stats());
    }


    @PreAuthorize("@ss.hasPermi('business:content:banner:list')")
    @GetMapping("/targets")
    public AjaxResult targets()
    {
        return success(bannerService.targets());
    }

    /** 调整轮播排序（置顶 / 上移 / 下移） */
    @PreAuthorize("@ss.hasPermi('business:content:banner:edit')")
    @Log(title = "滚动栏调序", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/move")
    public AjaxResult move(@PathVariable Long id, @RequestBody java.util.Map<String, String> body)
    {
        return toAjax(bannerService.moveBanner(id, body == null ? null : body.get("direction"), getUsername()));
    }

}
