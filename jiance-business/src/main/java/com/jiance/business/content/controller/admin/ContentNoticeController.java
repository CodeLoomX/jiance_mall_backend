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
import com.jiance.business.content.domain.CmsNotice;
import com.jiance.business.content.dto.NoticeQueryDTO;
import com.jiance.business.content.dto.NoticeSaveDTO;
import com.jiance.business.content.dto.NoticeStatusDTO;
import com.jiance.business.content.service.ContentNoticeService;
import com.jiance.common.annotation.Log;
import com.jiance.common.core.controller.BaseController;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.core.page.TableDataInfo;
import com.jiance.common.enums.BusinessType;

/**
 * 小程序公告管理端接口
 */
@RestController
@RequestMapping("/admin/content/notice")
public class ContentNoticeController extends BaseController
{
    private final ContentNoticeService noticeService;

    public ContentNoticeController(ContentNoticeService noticeService)
    {
        this.noticeService = noticeService;
    }

    /** 分页查询公告列表 */
    @PreAuthorize("@ss.hasPermi('business:content:notice:list')")
    @GetMapping("/list")
    public TableDataInfo list(NoticeQueryDTO query)
    {
        startPage();
        List<CmsNotice> list = noticeService.listNotices(query);
        return getDataTable(list);
    }

    /** 查询公告详情 */
    @PreAuthorize("@ss.hasPermi('business:content:notice:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(noticeService.getNoticeById(id));
    }

    /** 新增公告 */
    @PreAuthorize("@ss.hasPermi('business:content:notice:add')")
    @Log(title = "公告管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody NoticeSaveDTO dto)
    {
        return toAjax(noticeService.createNotice(dto, getUsername()));
    }

    /** 修改公告 */
    @PreAuthorize("@ss.hasPermi('business:content:notice:edit')")
    @Log(title = "公告管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody NoticeSaveDTO dto)
    {
        return toAjax(noticeService.updateNotice(dto, getUsername()));
    }

    /** 一键发布或撤回公告 */
    @PreAuthorize("@ss.hasPermi('business:content:notice:edit')")
    @Log(title = "公告管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status")
    public AjaxResult changeStatus(@PathVariable Long id, @Validated @RequestBody NoticeStatusDTO dto)
    {
        return toAjax(noticeService.changeNoticeStatus(id, dto.getStatus(), getUsername()));
    }

    /** 批量删除公告 */
    @PreAuthorize("@ss.hasPermi('business:content:notice:remove')")
    @Log(title = "公告管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(noticeService.deleteNotices(ids, getUsername()));
    }
}
