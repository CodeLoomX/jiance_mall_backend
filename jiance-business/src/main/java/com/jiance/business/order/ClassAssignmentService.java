package com.jiance.business.order;

import static com.jiance.business.order.TradeData.number;
import com.jiance.business.course.domain.BizCourseSchedule;
import com.jiance.business.course.mapper.BizCourseScheduleMapper;
import com.jiance.common.exception.ServiceException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClassAssignmentService {
    public record Assignment(Long scheduleId, Integer version, List<Long> orderIds) {}

    public record Transfer(Long fromId, Integer fromVersion, Long scheduleId, Integer version, Long orderId) {}

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void transfer(Transfer request, String actor) {
        if (request.fromId() == null || request.scheduleId() == null || request.orderId() == null
                || request.fromId().equals(request.scheduleId()))
            throw new ServiceException("请选择其他班级", 400);
        ClassTimetable.guard(db);
        // 调班统一先锁编号较小的班级，任一步失败回滚两边名额。
        if (request.fromId() > request.scheduleId()) schedules.lockSchedule(request.scheduleId());
        var ids = List.of(request.orderId());
        changeBatch(new Assignment(request.fromId(), request.fromVersion(), ids), true, actor, true);
        changeBatch(new Assignment(request.scheduleId(), request.version(), ids), false, actor, true);
    }

    private final TradeData db;
    private final BizCourseScheduleMapper schedules;

    public ClassAssignmentService(TradeData db, BizCourseScheduleMapper schedules) {
        this.db = db;
        this.schedules = schedules;
    }

    // 与退款、撤销收款采用相同的锁顺序，整批成功或整批回滚。
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void change(Assignment request, boolean remove, String actor) {
        ClassTimetable.guard(db);
        changeBatch(request,remove,actor,false);
    }

    private void changeBatch(Assignment request, boolean remove, String actor, boolean transfer) {
        var ids = request.orderIds();
        if (request.scheduleId() == null || ids == null || ids.isEmpty() || ids.size() > 100
                || ids.stream().anyMatch(Objects::isNull) || ids.stream().distinct().count() != ids.size())
            throw new ServiceException("请选择班级和学员，每次最多分配 100 人，请勿重复选择", 400);
        var plan = schedules.lockSchedule(request.scheduleId());
        if (plan == null || !Objects.equals(plan.getVersion(), request.version()))
            throw new ServiceException("班级信息已变更，请刷新后再操作", 409);
        String reason = plan.getUnavailableReason();
        if (reason != null && !(remove && ("已满班".equals(reason) || "已关闭".equals(reason) || "课表待补全".equals(reason))))
            throw new ServiceException(reason, 409);
        if (!remove && plan.getEnrolledCount() + ids.size() > plan.getCapacity())
            throw new ServiceException("所选人数超过班级剩余名额", 409);

        int mock = 0;
        for (long id : ids.stream().sorted().toList()) {
            var order = db.one("""
                select id,member_id,course_id,schedule_id,assigned_at,student_phone,student_name,pay_method,pay_status,order_status,seat_status
                from trade_order where id=? and biz_type='course' and pay_status in ('paid','unrecorded') and del_flag='0' for update
                """, id);
            if (order == null) throw new ServiceException("请选择有效且未申请退款的课程订单", 409);
            if (!remove && "unrecorded".equals(order.get("payStatus")))
                throw new ServiceException("请先核对并补录实收金额", 409);
            if (remove && !transfer && CourseJourney.hasRequest(db,id))
                throw new ServiceException("该学员已申请调班，请先调整班级或答复保留原班",409);
            if (transfer && !remove) CourseJourney.resolve(db,id,"transfer",actor);
            if (remove) unassign(plan, order);
            else assign(plan, order);
            if (!remove) CourseJourney.changed(db,id,transfer ? "调班通知" : "排班通知",
                plan.getScheduleName()+" · "+plan.getStartDate()+" "+plan.getStartTime()+" · "+plan.getLocation(),"waiting");
            else if (!transfer) CourseJourney.changed(db,id,"取消排班","已移出原班级，教务将重新安排。","none");
            if ("mock".equals(order.get("payMethod"))) mock++;
            db.event("order", id, (Long)order.get("memberId"), actor, remove ? "取消排班" : "分配班级",
                plan.getScheduleName() + " · " + plan.getStartDate() + " " + plan.getStartTime() + " · " + plan.getLocation());
        }

        if (!remove) ClassTimetable.check(db,plan.getId());
        int sign = remove ? -1 : 1;
        int realDelta = sign * (ids.size() - mock);
        int mockDelta = sign * mock;
        if (db.update("""
            update biz_course_schedule set enrolled_count=enrolled_count+?,mock_count=mock_count+?,version=version+1
            where id=? and enrolled_count+?>=0 and mock_count+?>=0
              and timestamp(start_date,start_time)>timestampadd(hour,8,utc_timestamp())
            """, realDelta, mockDelta, plan.getId(), realDelta, mockDelta) != 1)
            throw new ServiceException("班级名额或开班时间已变化，请刷新后核对", 409);
    }

    private void assign(BizCourseSchedule plan, Map<String,Object> order) {
        if (order.get("scheduleId") != null || !"pending_schedule".equals(order.get("orderStatus"))
                || !"none".equals(order.get("seatStatus")))
            throw new ServiceException("所选订单已排班或状态已变化，请刷新名单", 409);
        if (plan.getCourseId() != null && !plan.getCourseId().equals(order.get("courseId")))
            throw new ServiceException("所选班级与学员购买的课程不符", 409);
        if (db.count("""
            select count(*) from trade_order where schedule_id=? and seat_status in ('confirmed','held')
            and del_flag='0' and (member_id=? or (student_name=? and student_phone=?))
            """, plan.getId(), order.get("memberId"), order.get("studentName"), order.get("studentPhone")) > 0)
            throw new ServiceException("同一学员不能重复加入本班，请核对名单", 409);
        db.update("""
            update trade_order set schedule_id=?,schedule_name=?,start_date=?,start_time=?,location=?,
                assigned_at=now(),order_status='scheduled',seat_status='confirmed' where id=?
            """, plan.getId(), plan.getScheduleName(), plan.getStartDate(), plan.getStartTime(), plan.getLocation(), number(order,"id"));
    }

    private void unassign(BizCourseSchedule plan, Map<String,Object> order) {
        long id = number(order,"id");
        if (!plan.getId().equals(order.get("scheduleId")) || !"scheduled".equals(order.get("orderStatus"))
                || !"confirmed".equals(order.get("seatStatus")) || order.get("assignedAt") == null)
            throw new ServiceException("只能移出本班由教务分配且尚未开班的学员", 409);
        db.update("""
            update trade_order set schedule_id=null,schedule_name=null,start_date=null,start_time=null,location=null,
                assigned_at=null,order_status='pending_schedule',seat_status='none' where id=?
            """, id);
    }
}
