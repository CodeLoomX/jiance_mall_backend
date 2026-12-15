package com.jiance.business.course.controller.admin;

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
import com.jiance.business.course.domain.BizCourse;
import com.jiance.business.course.dto.CourseQueryDTO;
import com.jiance.business.course.dto.CourseSaveDTO;
import com.jiance.business.course.dto.CourseStatusDTO;
import com.jiance.business.course.service.BizCourseService;
import com.jiance.common.annotation.Log;
import com.jiance.common.core.controller.BaseController;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.core.page.TableDataInfo;
import com.jiance.common.enums.BusinessType;

/**
 * 认证课程管理端接口
 */
@RestController
@RequestMapping("/admin/course")
public class CourseController extends BaseController
{
    private final BizCourseService courseService;

    public CourseController(BizCourseService courseService)
    {
        this.courseService = courseService;
    }

    /** 分页查询认证课程列表 */
    @PreAuthorize("@ss.hasPermi('business:course:list')")
    @GetMapping("/list")
    public TableDataInfo list(CourseQueryDTO query)
    {
        startPage();
        List<BizCourse> list = courseService.listAdminCourses(query);
        return getDataTable(list);
    }

    /** 查询课程下拉选项（供开班计划关联选择） */
    @PreAuthorize("@ss.hasAnyPermi('business:course:list,business:course:schedule:list')")
    @GetMapping("/options")
    public AjaxResult options()
    {
        return success(courseService.listCourseOptions());
    }

    /** 查询课程详情 */
    @PreAuthorize("@ss.hasPermi('business:course:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(courseService.getAdminCourseById(id));
    }

    /** 新增认证课程 */
    @PreAuthorize("@ss.hasPermi('business:course:add')")
    @Log(title = "认证课程管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody CourseSaveDTO dto)
    {
        return toAjax(courseService.createCourse(dto, getUsername()));
    }

    /** 修改认证课程 */
    @PreAuthorize("@ss.hasPermi('business:course:edit')")
    @Log(title = "认证课程管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody CourseSaveDTO dto)
    {
        return toAjax(courseService.updateCourse(dto, getUsername()));
    }

    /** 上架 / 下架认证课程 */
    @PreAuthorize("@ss.hasPermi('business:course:edit')")
    @Log(title = "认证课程管理", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status")
    public AjaxResult changeStatus(@PathVariable Long id, @Validated @RequestBody CourseStatusDTO dto)
    {
        return toAjax(courseService.changeCourseStatus(id, dto.getStatus(), dto.getVersion(), getUsername()));
    }

    /** 批量删除认证课程 */
    @PreAuthorize("@ss.hasPermi('business:course:remove')")
    @Log(title = "认证课程管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(courseService.deleteCourses(ids, getUsername()));
    }

    /** 调整课程排序（置顶 / 上移 / 下移） */
    @PreAuthorize("@ss.hasPermi('business:course:edit')")
    @Log(title = "认证课程调序", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/move")
    public AjaxResult move(@PathVariable Long id, @RequestBody java.util.Map<String, String> body)
    {
        return toAjax(courseService.moveCourse(id, body == null ? null : body.get("direction"), getUsername()));
    }
}
