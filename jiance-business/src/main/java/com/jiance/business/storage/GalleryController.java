package com.jiance.business.storage;

import com.jiance.business.order.TradeData;
import com.jiance.common.annotation.Log;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.enums.BusinessType;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/gallery")
public class GalleryController {
    private final TradeData db;

    public GalleryController(TradeData db) {
        this.db = db;
    }

    @GetMapping("/list")
    @PreAuthorize("@ss.hasAnyPermi('business:gallery:list," + ImageLibrary.UPLOAD_PERMISSIONS + "')")
    public AjaxResult list(@RequestParam(defaultValue="") String keyword,
                           @RequestParam(defaultValue="false") boolean archived,
                           @RequestParam(defaultValue="1") int pageNum, @RequestParam(defaultValue="12") int pageSize) {
        if (archived && !SecurityUtils.hasPermi("business:gallery:list"))
            throw new ServiceException("没有查看归档图片的权限",403);
        var filter = new TradeData.Filter().where("archived=?",archived).search(keyword,"name");
        return db.page("id,name,url,bytes,create_time","biz_image",filter,"id desc",pageNum,pageSize);
    }

    public record Update(String name, Boolean archived) {}

    @PutMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('business:gallery:edit')")
    @Log(title="管理图库",businessType=BusinessType.UPDATE)
    public AjaxResult change(@PathVariable long id,@RequestBody Update body) {
        int changed = body.archived() == null
            ? db.update("update biz_image set name=? where id=?",TradeData.required(body.name(),255,"图片名称"),id)
            : db.update("update biz_image set archived=? where id=?",body.archived(),id);
        if (changed == 0) throw new ServiceException("图片不存在，请刷新图库",404);
        return AjaxResult.success();
    }
}
