package com.jiance.business.dashboard;

import com.jiance.business.order.TradeData;
import com.jiance.business.order.TradeScope;
import com.jiance.business.order.TradeTasks;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.utils.SecurityUtils;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {
    private static final String ACTIVE = "del_flag='0' and pay_status in ('paid','refunding','unrecorded') and pay_method<>'mock'";
    private final TradeData db;

    public DashboardController(TradeData db) {
        this.db = db;
    }

    @GetMapping("/admin/dashboard/overview")
    @PreAuthorize("@ss.hasPermi('dashboard:view')")
    @Transactional(readOnly = true)
    public AjaxResult overview() {
        var scope=TradeScope.current();
        var today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        var totals = db.one("""
            select coalesce(sum(if(pay_status='unrecorded',0,paid_fen)),0) income_fen,
                coalesce(sum(if(pay_time>=?,paid_fen,0)),0) today_income_fen,
                count(case when biz_type='course' then 1 end) registrations,
                count(case when biz_type='course' and coalesce(pay_time,create_time)>=? then 1 end) today_registrations,
                count(case when biz_type='product' then 1 end) products,
                count(case when biz_type='product' and coalesce(pay_time,create_time)>=? then 1 end) today_products
            from trade_order where
            """ + ACTIVE+" and "+scope.orders(""), today, today, today);
        totals.putAll(db.one("""
            select count(case when kind in ('course','product') then 1 end) inquiries,
                count(case when kind in ('course','product') and create_time>=? then 1 end) today_inquiries,
                count(case when kind='visit' then 1 end) visits
            from trade_inquiry where
            """ + scope.inquiries(""), today));
        totals.putAll(db.one("""
            select count(case when customer_source='wechat' then 1 end) members,
                count(case when customer_source='wechat' and create_time>=? then 1 end) today_members,
                count(case when customer_source='offline' then 1 end) offline_customers,
                count(*) customers,count(case when create_time>=? then 1 end) today_customers
            from trade_member where del_flag='0'
            """, today,today));
        boolean canViewOrders = SecurityUtils.hasPermi("business:order:list");
        return AjaxResult.success(Map.of("totals", totals, "trend", trend(today,scope), "plans", scope.courses()?plans():List.of(),
            "todos", canViewOrders ? todos(scope) : List.of()));
    }

    private List<Map<String,Object>> trend(LocalDate today,TradeScope scope) {
        var start = today.minusDays(6);
        var values = db.list("""
            select date(create_time) day_key, count(*) n, 'inquiries' metric
            from trade_inquiry where %s and kind in ('course','product') and create_time>=? group by date(create_time)
            union all
            select date(coalesce(pay_time,create_time)) day_key, count(*) n, if(biz_type='product','products','registrations') metric
            from trade_order where coalesce(pay_time,create_time)>=? and
            """.formatted(scope.inquiries("")) + ACTIVE + " and "+scope.orders("")+" group by date(coalesce(pay_time,create_time)),biz_type", start, start);
        List<Map<String,Object>> days = new ArrayList<>();
        for (int i=0; i<7; i++) {
            String date = start.plusDays(i).toString();
            long registrations=0, inquiries=0, products=0;
            for (var value: values) {
                if (!date.equals(value.get("dayKey"))) continue;
                if ("registrations".equals(value.get("metric"))) registrations=TradeData.number(value,"n");
                else if ("products".equals(value.get("metric"))) products=TradeData.number(value,"n");
                else inquiries=TradeData.number(value,"n");
            }
            days.add(Map.of("date",date,"products",products,"registrations",registrations,"inquiries",inquiries));
        }
        return days;
    }

    private List<Map<String,Object>> plans() {
        return db.list("""
            select s.id,s.course_id,c.name,s.schedule_name,s.start_date,s.start_time,s.capacity,s.enrolled_count,s.mock_count,
                (select count(*) from trade_order o where o.schedule_id=s.id and o.seat_status='confirmed'
                 and o.del_flag='0' and o.pay_method<>'mock') registrations
            from biz_course_schedule s left join biz_course c on c.id=s.course_id
            where s.del_flag='0' and s.enroll_status<>'archived'
            and (s.enrolled_count+s.mock_count>0 or s.enrollment_open=1)
            and timestamp(s.start_date,coalesce(s.start_time,'23:59:59'))>timestampadd(hour,8,utc_timestamp())
            order by s.start_date,s.start_time,s.id limit 5
            """);
    }

    private List<Map<String,Object>> todos(TradeScope scope) {
        String orders="select 'order' section,t.id,t.item_name,case when "+TradeTasks.ORDER_DUE+
            " then 'callback' when "+TradeTasks.FIRST_CONTACT+" then 'first_contact' "+
            "when t.pay_status='refunding' then t.pay_status else t.order_status end status,"+
            "t.pay_method,t.update_time,e.next_time due_time from trade_order"+TradeTasks.followJoin("order")+
            "where t.del_flag='0' and "+scope.orders("t.")+" and "+TradeTasks.ORDER_TODO;
        String inquiries="select 'inquiry',t.id,t.item_name,if(t.kind='visit' and t.status='pending','visit_pending',t.status),"+
            "null,t.update_time,if(t.kind='visit',t.reception_time,e.next_time) from trade_inquiry"+
            TradeTasks.followJoin("inquiry")+"where "+scope.inquiries("t.")+" and "+TradeTasks.INQUIRY_TODO;
        return db.list("select * from ("+orders+" union all "+inquiries+") tasks "+
            "order by (status='callback') desc, due_time is null,due_time,update_time desc,id desc limit 5");
    }
}
