package com.jiance.business.order;

import static com.jiance.business.order.TradeData.*;
import com.alibaba.fastjson2.JSON;
import com.jiance.common.exception.ServiceException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final TradeData db;
    private static final String SUMMARY="""
        order_no,biz_type,course_id,schedule_id,product_id,item_name,schedule_name,start_date,start_time,location,buyer_remark,
        teaching_mode,amount_fen,paid_fen,pay_method,pay_status,order_status,create_time,pay_time,refund_time,delivery_note
        """;

    public OrderService(TradeData db) {
        this.db=db;
    }

    static boolean fulfillable(Map<String,Object> order) {
        return "paid".equals(order.get("payStatus"))
            || ("offline".equals(order.get("payMethod")) && "unrecorded".equals(order.get("payStatus")));
    }

    public Map<String,Object> lookup(long member,String key) {
        var order=db.one("select order_no from trade_order where member_id=? and request_key=?",member,required(key,64,"请求编号"));
        return order==null?Map.of():order;
    }

    public List<Map<String,Object>> mine(long member) {
        return db.list("""
            select t.order_no,t.biz_type,t.course_id,t.schedule_id,t.product_id,t.item_name,
                coalesce(p.schedule_name,t.schedule_name) schedule_name,coalesce(p.start_date,t.start_date) start_date,
                coalesce(p.start_time,t.start_time) start_time,coalesce(p.location,t.location) location,t.buyer_remark,
                if(timestamp(p.start_date,p.start_time)>timestampadd(hour,8,utc_timestamp()),1,0) future,
                j.preference,j.reply,j.revision,t.teaching_mode,t.amount_fen,t.paid_fen,t.pay_method,t.pay_status,t.order_status,t.create_time,t.pay_time,
                t.refund_time,t.delivery_note
            from trade_order t left join trade_course_journey j on j.order_id=t.id left join biz_course_schedule p on p.id=t.schedule_id and t.order_status<>'completed'
            where t.member_id=? and t.del_flag='0' order by coalesce(t.pay_time,t.create_time) desc,t.id desc
            """,member);
    }

    public List<Map<String,Object>> purchases(long member,long courseId) {
        return db.list("select order_no,schedule_id,order_status,pay_status from trade_order where member_id=? and del_flag='0' and course_id=? and pay_status in ('paid','refunding','unrecorded') and order_status in ('pending_schedule','pending_confirm','scheduled') order by id desc",member,courseId);
    }

    public Map<String,Object> mine(long member,String no) {
        var row=db.one("select id,"+SUMMARY+",student_name,student_phone,snapshot from trade_order where member_id=? and order_no=?",member,no);
        if (row==null) throw new ServiceException("订单不存在",404);
        CourseJourney.details(db,row,number(row,"id"),false);
        row.remove("id");
        row.put("snapshot",JSON.parseObject((String)row.get("snapshot")));
        if ("paid".equals(row.get("payStatus"))) {
            var decision=db.one("""
                select e.detail from trade_event e join trade_order t on e.target_id=t.id
                where t.order_no=? and e.subject='order' and e.action='驳回退款' order by e.id desc limit 1
                """,no);
            if (decision!=null) row.put("refundReason",decision.get("detail"));
        }
        if (row.get("scheduleId")!=null && !"completed".equals(row.get("orderStatus"))) row.put("current",db.one(
            "select start_date,start_time,location,schedule_name,if(timestamp(start_date,start_time)>timestampadd(hour,8,utc_timestamp()),1,0) future from biz_course_schedule where id=?",row.get("scheduleId")));
        return row;
    }

    @Transactional
    public void requestRefund(long member,String no) {
        var order=db.one("select id from trade_order where member_id=? and order_no=? for update",member,no);
        if (order==null) throw new ServiceException("订单不存在",404);
        int count=db.update("""
            update trade_order set pay_status='refunding' where order_no=? and pay_method='mock' and pay_status='paid'
            and order_status in ('pending_schedule','pending_confirm','scheduled','pending_delivery')
            """,no);
        if (count!=1) throw new ServiceException("当前订单无法申请退款，请刷新后查看订单状态",409);
        db.event("order",number(order,"id"),member,"本人","申请退款","");
    }

    @Transactional
    public void handle(long id,String action,String note,String actor) {
        String text=clean(note,500);
        var first=db.one("select schedule_id,biz_type from trade_order where id=? and del_flag='0'",id);
        if (first==null) throw new ServiceException("订单不存在",404);
        TradeScope.current().require(first.get("bizType"));
        Map<String,Object> plan = null;
        if ("complete".equals(action) && "course".equals(first.get("bizType"))) {
            plan = db.one("""
            select start_date from biz_course_schedule where id=? and del_flag='0'
              and timestamp(start_date,coalesce(start_time,'23:59:59'))<=timestampadd(hour,8,utc_timestamp()) for update
            """,first.get("scheduleId"));
            if (plan == null) throw new ServiceException("尚未开班，请在课程结束后确认完成",409);
        }
        if ("approve".equals(action) && first.get("scheduleId")!=null)
            db.one("select id from biz_course_schedule where id=? for update",first.get("scheduleId"));
        var row=db.one("select * from trade_order where id=? for update",id);
        if (!Objects.equals(first.get("scheduleId"),row.get("scheduleId")))
            throw new ServiceException("排班已变化，请刷新订单",409);
        boolean course="course".equals(row.get("bizType"));
        String label;
        String state=(String)row.get("orderStatus");
        if ("approve".equals(action) || "reject".equals(action)) {
            if (!"refunding".equals(row.get("payStatus")) || !"mock".equals(row.get("payMethod")))
                throw new ServiceException("当前订单无需退款审核");
            if ("approve".equals(action)) {
                if (course && row.get("scheduleId")!=null && (!"confirmed".equals(row.get("seatStatus")) || db.update("""
                    update biz_course_schedule set mock_count=mock_count-1,version=version+1
                    where id=? and mock_count>0
                    """,row.get("scheduleId"))!=1)) throw new ServiceException("名额记录异常，请核对");
                db.update("""
                    update trade_order set pay_status='refunded',order_status='refunded',refund_time=now(),
                    seat_status=if(schedule_id is null,'none','released') where id=?
                    """,id);
                CourseJourney.resolve(db,id,"refund",actor);
                label="模拟退款成功";
            } else {
                text=required(text,500,"驳回原因");
                db.update("update trade_order set pay_status='paid' where id=?",id);
                label="驳回退款";
            }
        } else {
            if (course && !"paid".equals(row.get("payStatus")))
                throw new ServiceException("请先核对课程实收金额及支付状态",409);
            if (!fulfillable(row)) throw new ServiceException("订单支付状态已变化");
            String target;
            if ("schedule".equals(action) && course && row.get("scheduleId")!=null && "pending_confirm".equals(state)
                    && db.count("select count(*) from biz_schedule_lesson where schedule_id=?",row.get("scheduleId"))==0)
                throw new ServiceException("请先补齐班级课表",409);
            if ("schedule".equals(action) && course && row.get("scheduleId")!=null && "pending_confirm".equals(state)) {
                target="scheduled";
                label="确认排班";
                CourseJourney.changed(db,id,"排班通知","教务已确认班级，请查看时间和地点。","waiting");
            } else if ("complete".equals(action) && (course?"scheduled":"pending_delivery").equals(state)) {
                if (course) {
                    if (db.count("select count(*) from trade_course_journey where order_id=? and reply='change'",id)>0)
                        throw new ServiceException("请先处理学员的调整申请",409);
                    ClassTimetable.finish(db,id,number(row,"scheduleId"),(String)row.get("snapshot"));
                }
                target="completed";
                label=course?"完成课程":"确认交付";
                if (!course) text=required(text,500,"交付说明");
            } else throw new ServiceException("请刷新订单状态");
            db.update("update trade_order set order_status=?,delivery_note=if(?='',delivery_note,?) where id=?",target,text,text,id);
        }
        db.event("order",id,(Long)row.get("memberId"),actor,label,text);
    }
}
