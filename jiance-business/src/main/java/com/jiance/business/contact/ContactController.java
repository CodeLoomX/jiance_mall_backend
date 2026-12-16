package com.jiance.business.contact;

import com.jiance.business.order.TradeData;
import com.jiance.common.annotation.Log;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.enums.BusinessType;
import com.jiance.common.utils.SecurityUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/contact")
public class ContactController {
    private final ContactBook book;
    private final TradeData db;

    public ContactController(ContactBook book, TradeData db) {
        this.book = book;
        this.db = db;
    }

    private static final String FIELDS = """
        c.id,c.name,c.phone,c.wechat,c.qrcode_url,
        exists(select 1 from cms_intro_config where config_key='company_profile'
          and del_flag='0' and content_json->>'$.contactId'=c.id) as is_company
        """;

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('business:contact:list')")
    public AjaxResult list(@RequestParam(defaultValue="") String keyword,
                           @RequestParam(defaultValue="1") int pageNum, @RequestParam(defaultValue="10") int pageSize) {
        return db.page(FIELDS + """
            ,c.version,(select count(*) from biz_course where contact_id=c.id and del_flag='0') as courses,
            (select count(*) from biz_product where contact_id=c.id and del_flag='0') as products
            ""","biz_contact c",new TradeData.Filter().search(keyword,"c.name","c.phone","c.wechat"),
            "is_company desc,c.id desc",pageNum,pageSize);
    }

    @GetMapping("/options")
    @PreAuthorize("@ss.hasAnyPermi('business:contact:list,business:content:intro:query,business:content:intro:edit,"
        + "business:course:add,business:course:edit,business:product:add,business:product:edit')")
    public AjaxResult options() {
        return AjaxResult.success(db.list("select "+FIELDS+" from biz_contact c order by is_company desc,c.id desc"));
    }

    @PostMapping
    @PreAuthorize("@ss.hasPermi('business:contact:edit')")
    @Log(title="维护联系方式", businessType=BusinessType.UPDATE, isSaveRequestData=false)
    public AjaxResult save(@RequestBody ContactBook.Entry entry) {
        book.save(entry, SecurityUtils.getUsername());
        return AjaxResult.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('business:contact:remove')")
    @Log(title="删除联系方式", businessType=BusinessType.DELETE)
    public AjaxResult remove(@PathVariable long id) {
        book.remove(id);
        return AjaxResult.success();
    }
}
