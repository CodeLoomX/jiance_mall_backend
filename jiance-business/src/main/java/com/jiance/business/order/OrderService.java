package com.jiance.business.order;

import static com.jiance.business.order.TradeData.*;
import com.alibaba.fastjson2.JSON;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.common.exception.ServiceException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final TradeData db;
    private final ContentCacheService cache;
    private static final String SUMMARY="""
        order_no,biz_type,course_id,schedule_id,product_id,item_name,schedule_name,start_date,start_time,location,buyer_remark,
        teaching_mode,amount_fen,paid_fen,pay_method,pay_status,order_status,create_time,pay_time,refund_time,delivery_note
        """;

    public OrderService(TradeData db,ContentCacheService cache) {
        this.db=db;
        this.cache=cache;
    }

    public Map<String,Object> lookup(long member,String key) {
        var order=db.one("select order_no from trade_order where member_id=? and request_key=?",member,required(key,64,"请求编号"));
        return order==null?Map.of():order;
    }

    public List<Map<String,Object>> mine(long member) {
        return db.list("select "+SUMMARY+" from trade_order where member_id=? and del_flag='0' order by id desc",member);
    }

    public List<Map<String,Object>> purchases(long member,long courseId) {
        return db.list("select order_no,schedule_id,order_status,pay_status from trade_order where member_id=? and del_flag='0' and course_id=? and seat_status='confirmed'",member,courseId);
    }

    public Map<String,Object> mine(long member,String no) {
        var row=db.one("select "+SUMMARY+",student_name,student_phone,snapshot from trade_order where member_id=? and order_no=?",member,no);
        if (row==null) throw new ServiceException("订单不存在",404);
        row.put("snapshot",JSON.parseObject((String)row.get("snapshot")));
        if ("paid".equals(row.get("payStatus"))) {
            var decision=db.one("""
                select e.detail from trade_event e join trade_order t on e.target_id=t.id
                where t.order_no=? and e.subject='order' and e.action='驳回退款' order by e.id desc limit 1
                """,no);
            if (decision!=null) row.put("refundReason",decision.get("detail"));
        }
        if (row.get("scheduleId")!=null) row.put("current",db.one(
            "select start_date,start_time,location,schedule_name from biz_course_schedule where id=?",row.get("scheduleId")));
        return row;
    }

    @Transactional
    public void requestRefund(long member,String no) {
        var order=db.one("select id from trade_order where member_id=? and order_no=? for update",member,no);
        if (order==null) throw new ServiceException("订单不存在",404);
        int count=db.update("""
            update trade_order set pay_status='refunding' where order_no=? and pay_method='mock' and pay_status='paid'
            and order_status in ('pending_confirm','scheduled','pending_delivery')
            """,no);
        if (count!=1) throw new ServiceException("当前订单无法申请退款");
        db.event("order",number(order,"id"),member,"本人","申请退款","");
    }

    @Transactional
    public void handle(long id,String action,String note,String actor) {
        String text=clean(note,500);
        var first=db.one("select schedule_id from trade_order where id=?",id);
        if (first==null) throw new ServiceException("订单不存在",404);
        if ("approve".equals(action) && first.get("scheduleId")!=null)
            db.one("select id from biz_course_schedule where id=? for update",first.get("scheduleId"));
        var row=db.one("select * from trade_order where id=? for update",id);
        boolean course="course".equals(row.get("bizType"));
        String label;
        String state=(String)row.get("orderStatus");
        if ("approve".equals(action) || "reject".equals(action)) {
            if (!"refunding".equals(row.get("payStatus")) || !"mock".equals(row.get("payMethod")))
                throw new ServiceException("当前订单无需退款审核");
            if ("approve".equals(action)) {
                if (course && (!"confirmed".equals(row.get("seatStatus")) || db.update("""
                    update biz_course_schedule set mock_count=mock_count-1,version=version+1
                    where id=? and mock_count>0
                    """,row.get("scheduleId"))!=1)) throw new ServiceException("名额记录异常，请核对");
                db.update("""
                    update trade_order set pay_status='refunded',order_status='refunded',refund_time=now(),
                    seat_status=if(biz_type='course','released','none') where id=?
                    """,id);
                cache.evictHomeInit();
                label="模拟退款成功";
            } else {
                text=required(text,500,"驳回原因");
                db.update("update trade_order set pay_status='paid' where id=?",id);
                label="驳回退款";
            }
        } else {
            if (!"paid".equals(row.get("payStatus"))) throw new ServiceException("订单支付状态已变化");
            String target;
            if ("schedule".equals(action) && course && "pending_confirm".equals(state)) {
                target="scheduled";
                label="确认排班";
            } else if ("complete".equals(action) && (course?"scheduled":"pending_delivery").equals(state)) {
                target="completed";
                label=course?"完成课程":"确认交付";
                if (!course) text=required(text,500,"交付说明");
            } else throw new ServiceException("请刷新订单状态");
            db.update("update trade_order set order_status=?,delivery_note=if(?='',delivery_note,?) where id=?",target,text,text,id);
        }
        db.event("order",id,(Long)row.get("memberId"),actor,label,text);
    }
}
