package com.jiance.business.course.controller.admin;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import com.jiance.common.annotation.Log;
import com.jiance.common.enums.BusinessType;
import com.jiance.common.core.controller.BaseController;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.core.page.TableDataInfo;
import com.jiance.business.course.service.CategoryService;
import com.jiance.business.course.dto.CategorySaveDTO;

@RestController
@RequestMapping("/admin/course/category")
public class CategoryController extends BaseController
{
    private final CategoryService service;

    public CategoryController(CategoryService service)
    {
        this.service = service;
    }

    @PreAuthorize("@ss.hasPermi('business:course:category:list')")
    @GetMapping("/list")
    public TableDataInfo list()
    {
        startPage();
        return getDataTable(service.list(false));
    }

    @PreAuthorize("@ss.hasAnyPermi('business:course:category:list,business:course:list,business:course:schedule:list,business:content:banner:list')")
    @GetMapping("/options")
    public AjaxResult options()
    {
        return success(service.list(false));
    }

    @PreAuthorize("@ss.hasPermi('business:course:category:add')")
    @Log(title = "认证类别", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody CategorySaveDTO item)
    {
        return toAjax(service.save(null, item));
    }

    @PreAuthorize("@ss.hasPermi('business:course:category:edit')")
    @Log(title = "认证类别", businessType = BusinessType.UPDATE)
    @PutMapping("/{code}")
    public AjaxResult edit(@PathVariable String code, @Validated @RequestBody CategorySaveDTO item)
    {
        return toAjax(service.save(code, item));
    }

    @PreAuthorize("@ss.hasPermi('business:course:category:remove')")
    @Log(title = "认证类别", businessType = BusinessType.DELETE)
    @DeleteMapping("/{code}")
    public AjaxResult remove(@PathVariable String code)
    {
        return toAjax(service.remove(code));
    }

    @PreAuthorize("@ss.hasPermi('business:course:category:edit')")
    @Log(title = "认证类别调序", businessType = BusinessType.UPDATE)
    @PutMapping("/{code}/move")
    public AjaxResult move(@PathVariable String code, @RequestBody java.util.Map<String, String> body)
    {
        return toAjax(service.move(code, body == null ? null : body.get("direction")));
    }
}
