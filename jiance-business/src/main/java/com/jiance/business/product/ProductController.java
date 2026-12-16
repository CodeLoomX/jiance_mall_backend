package com.jiance.business.product;

import com.jiance.business.order.PaymentMode;
import com.jiance.common.annotation.Log;
import com.jiance.common.enums.BusinessType;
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

    private final PaymentMode payment;

    public ProductController(ProductService service, PaymentMode payment) {
        this.payment=payment;
        this.service=service;
    }

    @GetMapping("/miniapp/product/list")
    public AjaxResult catalog() {
        var products=service.catalog();
        if (!payment.available()) products.forEach(item -> item.put("onlinePayEnabled",false));
        return success(products);
    }

    @GetMapping("/miniapp/product/{id}")
    public AjaxResult product(@PathVariable long id) {
        var item=service.detail(id,false,false);
        if (!payment.available()) item.put("onlinePayEnabled",false);
        return success(item);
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
    @Log(title="新增商品",businessType=BusinessType.INSERT,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult create(@RequestBody ProductService.Product product) {
        if (product.id()!=null) throw new ServiceException("请勿指定商品编号");
        service.save(product,SecurityUtils.getUsername());
        return success();
    }

    @PutMapping("/admin/product")
    @PreAuthorize("@ss.hasPermi('business:product:edit')")
    @Log(title="修改商品",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult edit(@RequestBody ProductService.Product product) {
        if (product.id()==null) throw new ServiceException("缺少商品编号");
        service.save(product,SecurityUtils.getUsername());
        return success();
    }

    @PutMapping("/admin/product/{id}/status")
    @PreAuthorize("@ss.hasPermi('business:product:publish')")
    @Log(title="商品上下架",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult publish(@PathVariable long id,@RequestBody ProductService.Publish body) {
        service.publish(id,body,SecurityUtils.getUsername());
        return success();
    }

    @DeleteMapping("/admin/product/{id}")
    @PreAuthorize("@ss.hasPermi('business:product:remove')")
    @Log(title="删除商品",businessType=BusinessType.DELETE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult remove(@PathVariable long id) {
        service.remove(id,SecurityUtils.getUsername());
        return success();
    }
}
