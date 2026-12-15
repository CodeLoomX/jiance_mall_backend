package com.jiance.business.course.controller.admin;

import java.util.List;
import com.jiance.business.report.BusinessSheet;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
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
import com.jiance.business.course.domain.BizCourseSchedule;
import com.jiance.business.course.dto.ScheduleQueryDTO;
import com.jiance.business.course.dto.ScheduleSaveDTO;
import com.jiance.business.course.service.BizCourseScheduleService;
import com.jiance.common.annotation.Log;
import com.jiance.common.core.controller.BaseController;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.core.page.TableDataInfo;
import com.jiance.common.enums.BusinessType;

/**
 * 开班计划管理端接口
 */
@RestController
@RequestMapping("/admin/course/schedule")
public class CourseScheduleController extends BaseController
{
    private final BizCourseScheduleService scheduleService;

    public CourseScheduleController(BizCourseScheduleService scheduleService)
    {
        this.scheduleService = scheduleService;
    }

    /** 分页查询开班计划列表 */
    @PreAuthorize("@ss.hasPermi('business:course:schedule:list')")
    @GetMapping("/list")
    public TableDataInfo list(ScheduleQueryDTO query)
    {
        startPage();
        List<BizCourseSchedule> list = scheduleService.listAdminSchedules(query);
        return getDataTable(list);
    }

    /** 查询班期详情 */
    @PreAuthorize("@ss.hasPermi('business:course:schedule:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(scheduleService.getAdminScheduleById(id));
    }

    /** 查看某班期已报名学员名单 */
    @PreAuthorize("@ss.hasPermi('business:course:schedule:students')")
    @GetMapping("/{id}/students")
    public AjaxResult listStudents(@PathVariable Long id)
    {
        return success(scheduleService.listScheduleStudents(id));
    }

    @PreAuthorize("@ss.hasPermi('business:course:schedule:students') and @ss.hasPermi('business:course:schedule:export')")
    @Log(title="导出学员名单",businessType=BusinessType.EXPORT,isSaveRequestData=false)
    @PostMapping("/{id}/students/export")
    public void export(@PathVariable Long id,HttpServletResponse response) throws IOException {
        var plan=scheduleService.getAdminScheduleById(id);
        try (var sheet=new BusinessSheet("学员名单","课程","班期","开班时间","学员","联系电话","订单号","渠道","状态","备注")) {
            for (var student:scheduleService.listScheduleStudents(id)) {
                sheet.append(plan.getCourseName(),plan.getScheduleName(),plan.getStartDate()+
                    (plan.getStartTime()==null ? "" : " "+plan.getStartTime()),student.getStudentName(),
                    student.getStudentPhone(),student.getOrderNo(),BusinessSheet.label(student.getPayMethod()),
                    BusinessSheet.label(student.getOrderStatus()),student.getBuyerRemark());
            }
            sheet.write(response);
        }
    }

    /** 新增开班计划 */
    @PreAuthorize("@ss.hasPermi('business:course:schedule:add')")
    @Log(title = "开班计划管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody ScheduleSaveDTO dto)
    {
        return toAjax(scheduleService.createSchedule(dto, getUsername()));
    }

    /** 修改开班计划 */
    @PreAuthorize("@ss.hasPermi('business:course:schedule:edit')")
    @Log(title = "开班计划管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody ScheduleSaveDTO dto)
    {
        return toAjax(scheduleService.updateSchedule(dto, getUsername()));
    }

    /** 批量删除开班计划 */
    @PreAuthorize("@ss.hasPermi('business:course:schedule:remove')")
    @Log(title = "开班计划管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(scheduleService.deleteSchedules(ids, getUsername()));
    }

    @PreAuthorize("@ss.hasAnyPermi('business:course:schedule:add,business:course:schedule:edit')")
    @GetMapping("/conflicts")
    public AjaxResult conflicts(Long id, java.time.LocalDate date, String location)
    {
        if (date == null || location == null || location.isBlank()) return success(java.util.List.of());
        return success(scheduleService.conflicts(id, date, location));
    }

}
