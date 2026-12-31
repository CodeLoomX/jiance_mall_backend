package com.jiance.business.order;

import com.jiance.business.customer.MemberSessions.Session;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import static com.jiance.business.order.TradeData.*;
import static com.jiance.common.core.domain.AjaxResult.success;

@RestController
public class CourseJourneyController {
    private final TradeData db;
    private final ScheduleMessenger messenger;
    private final PaymentMode mode;
    public CourseJourneyController(TradeData db, ScheduleMessenger messenger, PaymentMode mode) {
        this.db=db;
        this.messenger=messenger;
        this.mode=mode;
    }

    public record Settings(int contactHours,String instructions,int version) {}
    public record Response(String action,String reason,int revision) {}
    public record Consent(String templateId,int revision) {}

    @GetMapping("/admin/order/environment")
    public AjaxResult environment() {
        return success(Map.of("rehearsal",mode.rehearsal(),"wechatReady",messenger.enabled()));
    }

    @PreAuthorize("@ss.hasPermi('business:course:edit')")
    @GetMapping("/admin/course/enrollment-policy")
    public AjaxResult settings() { return success(CourseJourney.policy(db)); }

    @PreAuthorize("@ss.hasPermi('business:course:edit')")
    @PostMapping("/admin/course/enrollment-policy")
    public AjaxResult save(@RequestBody Settings body) {
        if (body.contactHours()<1 || body.contactHours()>720) throw new ServiceException("请填写 1 至 720 小时",400);
        if (db.update("""
            update trade_course_policy set contact_hours=?,instructions=?,version=version+1 where id=1 and version=?
            """,body.contactHours(),required(body.instructions(),180,"开班说明"),body.version())!=1)
            throw new ServiceException("报名说明已被其他人修改，请重新打开",409);
        return success();
    }

    @Transactional
    @PostMapping("/miniapp/order/{no}/arrangement")
    public AjaxResult respond(@RequestAttribute Session mp,@PathVariable String no,@RequestBody Response response) {
        var row=db.one("""
            select o.id,o.member_id,j.reply,j.revision from trade_order o
            join trade_course_journey j on j.order_id=o.id join biz_course_schedule s on s.id=o.schedule_id
            where o.member_id=? and o.order_no=? and o.del_flag='0' and o.biz_type='course'
              and o.order_status='scheduled' and o.pay_status='paid' and o.seat_status='confirmed'
              and s.del_flag='0' and timestamp(s.start_date,s.start_time)>timestampadd(hour,8,utc_timestamp()) for update
            """,mp.id(),no);
        if (row==null || number(row,"revision")!=response.revision())
            throw new ServiceException("安排已变化或已开班，请刷新后查看",409);
        boolean accept="accept".equals(response.action());
        if (!accept && !"change".equals(response.action())) throw new ServiceException("请选择确认或申请调整",400);
        String reason=accept ? null : required(response.reason(),180,"调整原因");
        String next=accept?"accepted":"change";
        if (next.equals(row.get("reply")) && accept) return success();
        if (!"waiting".equals(row.get("reply")) && !( !accept && "accepted".equals(row.get("reply"))))
            throw new ServiceException("已提交调整申请，请等待教务处理",409);
        long id=number(row,"id");
        if (!accept)
            db.update("insert into trade_schedule_request(order_id,revision,reason) values(?,?,?)",id,response.revision(),reason);
        db.update("update trade_course_journey set reply=?,reason=? where order_id=?",next,reason,id);
        db.event("order",id,mp.id(),"本人",accept?"确认上课安排":"申请调整班级",reason);
        return success();
    }

    @PreAuthorize(TradeAdminController.CAN_ASSIGN)
    @Transactional
    @PostMapping("/admin/order/{id}/keep-schedule")
    public AjaxResult keep(@PathVariable long id,@RequestBody Response body) {
        var row=db.one("""
            select t.member_id,j.revision from trade_order t join trade_course_journey j on j.order_id=t.id
            where t.id=? and t.biz_type='course' and t.pay_status='paid' and t.order_status='scheduled'
              and t.del_flag='0' and j.reply='change' for update
            """,id);
        if (row==null || number(row,"revision")!=body.revision()) throw new ServiceException("申请已处理或安排已变化，请刷新",409);
        String reason=required(body.reason(),180,"保留原班原因");
        CourseJourney.resolve(db,id,"keep",SecurityUtils.getUsername());
        CourseJourney.changed(db,id,"保留原班",reason,"waiting");
        db.event("order",id,(Long)row.get("memberId"),SecurityUtils.getUsername(),"保留原班",reason);
        return success();
    }

    @Transactional
    @PostMapping("/miniapp/order/{no}/subscribe")
    public AjaxResult subscribe(@RequestAttribute Session mp,@PathVariable String no,@RequestBody Consent consent) {
        if (!messenger.enabled() || !messenger.template().equals(consent.templateId()))
            throw new ServiceException("订阅模板已变化，请刷新",409);
        var row=db.one("""
            select o.id from trade_order o join trade_course_journey j on j.order_id=o.id
              join trade_member m on o.member_id=m.id
            where o.order_no=? and o.member_id=? and o.del_flag='0' and o.pay_status='paid'
              and o.biz_type='course' and o.order_status in ('pending_schedule','scheduled')
              and j.revision=? and m.appid=? and m.del_flag='0' for update
            """,no,mp.id(),consent.revision(),messenger.appid());
        if (row==null) throw new ServiceException("订单状态已变更，请刷新后重试",409);
        db.update("update trade_course_journey set subscribed_template=? where order_id=?",messenger.template(),row.get("id"));
        return success();
    }
}
