package com.jiance.business.product;

import com.jiance.common.core.domain.AjaxResult;
import static com.jiance.common.core.domain.AjaxResult.success;
import com.jiance.common.utils.SecurityUtils;
import com.jiance.common.exception.ServiceException;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service=service;
    }

    @GetMapping("/miniapp/product/list")
    public AjaxResult catalog() {
        return success(service.catalog());
    }

    @GetMapping("/miniapp/product/{id}")
    public AjaxResult product(@PathVariable long id) {
        return success(service.detail(id,false,false));
    }

    @GetMapping("/admin/product/list")
    @PreAuthorize("@ss.hasPermi('business:product:list')")
    public AjaxResult list(@RequestParam Map<String,String> q,@RequestParam(defaultValue="1") int pageNum,
                           @RequestParam(defaultValue="10") int pageSize) {
        return service.list(q,pageNum,pageSize);
    }

    @GetMapping("/admin/product/{id}")
    @PreAuthorize("@ss.hasPermi('business:product:query')")
    public AjaxResult detail(@PathVariable long id) {
        return success(service.detail(id,true,false));
    }

    @PostMapping("/admin/product")
    @PreAuthorize("@ss.hasPermi('business:product:add')")
    public AjaxResult create(@RequestBody ProductService.Product product) {
        if (product.id()!=null) throw new ServiceException("请勿指定商品编号");
        service.save(product,SecurityUtils.getUsername());
        return success();
    }

    @PutMapping("/admin/product")
    @PreAuthorize("@ss.hasPermi('business:product:edit')")
    public AjaxResult edit(@RequestBody ProductService.Product product) {
        if (product.id()==null) throw new ServiceException("缺少商品编号");
        service.save(product,SecurityUtils.getUsername());
        return success();
    }

    @PutMapping("/admin/product/{id}/status")
    @PreAuthorize("@ss.hasPermi('business:product:publish')")
    public AjaxResult publish(@PathVariable long id,@RequestBody ProductService.Publish body) {
        service.publish(id,body,SecurityUtils.getUsername());
        return success();
    }

    @DeleteMapping("/admin/product/{id}")
    @PreAuthorize("@ss.hasPermi('business:product:remove')")
    public AjaxResult remove(@PathVariable long id) {
        service.remove(id,SecurityUtils.getUsername());
        return success();
    }
}
