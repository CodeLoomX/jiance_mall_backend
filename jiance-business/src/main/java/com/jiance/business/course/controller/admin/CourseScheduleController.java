package com.jiance.business.course.controller.admin;

import java.util.List;
import com.jiance.business.course.domain.Lesson;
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
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import java.util.Objects;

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
        if (query.isUnmatchedOnly() && (!SecurityUtils.hasPermi("business:course:schedule:students")
                || !SecurityUtils.hasPermi("business:scope:course")))
            throw new ServiceException("没有查看学员名单的权限",403);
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
    @PreAuthorize("@ss.hasPermi('business:course:schedule:students') and @ss.hasPermi('business:scope:course')")
    @GetMapping("/{id}/students")
    public AjaxResult listStudents(@PathVariable Long id)
    {
        var roster = scheduleService.getRoster(id);
        var plan = roster.plan();
        return success(roster.students()).put("registered", roster.registered()).put("unmatched", roster.unmatched())
            .put("scheduleName", plan.getScheduleName()).put("courseId", plan.getCourseId())
            .put("enrollStatus", plan.getEnrollStatus()).put("unavailableReason", plan.getUnavailableReason());
    }

    @PreAuthorize("@ss.hasPermi('business:course:schedule:students') and @ss.hasPermi('business:scope:course') and @ss.hasPermi('business:course:schedule:export')")
    @Log(title="导出学员名单",businessType=BusinessType.EXPORT,isSaveRequestData=false)
    @PostMapping("/{id}/students/export")
    public void export(@PathVariable Long id,@org.springframework.web.bind.annotation.RequestParam(defaultValue="") String reply,HttpServletResponse response) throws IOException {
        var roster = scheduleService.getRoster(id);
        var plan = roster.plan();
        try (var sheet=new BusinessSheet("学员名单","课程","班期","开班时间","学员","联系电话","订单号","渠道","状态","学员反馈","备注","客户 ID","收款时间","支付状态")) {
            for (var student:roster.students()) {
                String feedback=student.getReply()==null?"none":student.getReply();
                if (!reply.isBlank() && !reply.equals(feedback)) continue;
                String label=switch(feedback) {
                    case "waiting" -> "待确认";
                    case "accepted" -> "已确认";
                    case "change" -> "申请调班";
                    default -> "无需确认";
                };
                sheet.append(student.getItemName(),plan.getScheduleName(),plan.getStartDate()+
                    (plan.getStartTime()==null ? "" : " "+plan.getStartTime()),student.getStudentName(),
                    student.getStudentPhone(),student.getOrderNo(),BusinessSheet.label(student.getPayMethod()),
                    BusinessSheet.label(student.getOrderStatus()),label,student.getBuyerRemark(),
                    Objects.toString(student.getMemberId(),"访客"),student.getPayTime(),BusinessSheet.label(student.getPayStatus()));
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

    public record RoomCheck(Long id, String location, List<Lesson> lessons) {}

    @PreAuthorize("@ss.hasAnyPermi('business:course:schedule:add,business:course:schedule:edit')")
    @PostMapping("/conflicts")
    public AjaxResult roomConflicts(@RequestBody RoomCheck request) {
        return success(scheduleService.roomConflicts(request.id(), request.location(), request.lessons()));
    }
}
