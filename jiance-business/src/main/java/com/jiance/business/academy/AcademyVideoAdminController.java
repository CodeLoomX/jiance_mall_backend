package com.jiance.business.academy;

import com.jiance.common.core.controller.BaseController;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.core.page.TableDataInfo;
import com.jiance.common.exception.ServiceException;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/content/academy-video")
public class AcademyVideoAdminController extends BaseController
{
    private final AcademyVideoService service;
    private final AcademyVideoFiles files;

    AcademyVideoAdminController(AcademyVideoService service, AcademyVideoFiles files)
    {
        this.service = service;
        this.files = files;
    }

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('business:content:academy:query')")
    public TableDataInfo list()
    {
        startPage();
        return getDataTable(service.adminList());
    }

    @PostMapping(value = "/upload", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @PreAuthorize("@ss.hasPermi('business:content:academy:edit')")
    public AjaxResult upload(@RequestParam(required = false) String id, @RequestParam(required = false) String title,
                             HttpServletRequest request) throws IOException
    {
        if (id == null) AcademyVideoService.validTitle(title);
        else if (!AcademyVideoFiles.validId(id)) throw new ServiceException("视频不存在");
        String assetId = AcademyVideoFiles.newId();
        files.receive(assetId, request.getContentLengthLong(), request.getInputStream());
        try
        {
            String videoId = service.enqueue(id, title, assetId, getUsername());
            return success(Map.of("id", videoId, "assetId", assetId));
        }
        catch (ServiceException ex)
        {
            AcademyVideoFiles.removeDirectory(files.asset(assetId));
            throw ex;
        }
    }

    public record Title(String title) {}

    @PutMapping("/{id}/title")
    @PreAuthorize("@ss.hasPermi('business:content:academy:edit')")
    public AjaxResult rename(@PathVariable String id, @RequestBody Title body)
    {
        service.rename(id, body.title(), getUsername());
        return success();
    }

    @PutMapping("/{id}/publish/{assetId}")
    @PreAuthorize("@ss.hasPermi('business:content:academy:edit')")
    public AjaxResult publish(@PathVariable String id, @PathVariable String assetId)
    {
        service.publish(id, assetId, getUsername());
        return success();
    }

    @PutMapping("/{id}/unpublish")
    @PreAuthorize("@ss.hasPermi('business:content:academy:edit')")
    public AjaxResult unpublish(@PathVariable String id)
    {
        service.unpublish(id, getUsername());
        return success();
    }

    @PostMapping("/{id}/retry/{assetId}")
    @PreAuthorize("@ss.hasPermi('business:content:academy:edit')")
    public AjaxResult retry(@PathVariable String id, @PathVariable String assetId)
    {
        service.retry(id, assetId);
        return success();
    }

    @PostMapping("/{id}/preview/{assetId}")
    @PreAuthorize("@ss.hasPermi('business:content:academy:query')")
    public AjaxResult preview(@PathVariable String id, @PathVariable String assetId)
    {
        return success(Map.of("url", service.previewUrl(id, assetId)));
    }
}
