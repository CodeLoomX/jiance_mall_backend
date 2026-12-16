package com.jiance.business.storage;

import com.jiance.business.order.TradeData;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import java.util.Arrays;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** 后台单文件、批量上传共用同一入口。账号头像不经过这里。 */
@Service
public class ImageLibrary {
    static final String UPLOAD_PERMISSIONS = "business:gallery:edit,system:notice:add,system:notice:edit,"
        + "business:contact:edit,business:content:intro:edit,business:content:academy:edit,"
        + "business:content:banner:edit,business:content:banner:add,business:course:add,business:course:edit,"
        + "business:course:category:add,business:course:category:edit,business:product:add,business:product:edit";

    private final ImageStorage storage;
    private final TradeData db;

    public ImageLibrary(ImageStorage storage, TradeData db) {
        this.storage = storage;
        this.db = db;
    }

    public String upload(MultipartFile file) throws Exception {
        if (!ImageStorage.isImage(file)) return storage.upload(file,false);
        if (Arrays.stream(UPLOAD_PERMISSIONS.split(",")).noneMatch(SecurityUtils::hasPermi))
            throw new ServiceException("没有上传业务图片的权限",403);
        String name = TradeData.required(file.getOriginalFilename(),255,"图片名称");
        String actor = SecurityUtils.getUsername();
        long size = file.getSize();
        String url = storage.upload(file,false);
        try {
            db.update("insert into biz_image(name,url,bytes,create_by) values(?,?,?,?)",name,url,size,actor);
        } catch (RuntimeException error) {
            storage.discardUpload(url);
            throw new ServiceException("图库登记失败，请稍后重试",503);
        }
        return url;
    }
}
