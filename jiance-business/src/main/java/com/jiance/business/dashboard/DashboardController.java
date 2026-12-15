package com.jiance.business.dashboard;

import com.jiance.business.order.TradeData;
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
    private static final String ACTIVE = "del_flag='0' and pay_status in ('paid','refunding') and pay_method<>'mock'";
    private final TradeData db;

    public DashboardController(TradeData db) {
        this.db = db;
    }

    @GetMapping("/admin/dashboard/overview")
    @PreAuthorize("@ss.hasPermi('dashboard:view')")
    @Transactional(readOnly = true)
    public AjaxResult overview() {
        var today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        var totals = db.one("""
            select coalesce(sum(paid_fen),0) income_fen,
                coalesce(sum(if(pay_time>=?,paid_fen,0)),0) today_income_fen,
                count(case when seat_status='confirmed' then 1 end) registrations,
                count(case when seat_status='confirmed' and pay_time>=? then 1 end) today_registrations,
                count(case when biz_type='product' then 1 end) products
            from trade_order where
            """ + ACTIVE, today, today);
        totals.putAll(db.one("""
            select count(case when kind in ('course','product') then 1 end) inquiries,
                count(case when kind in ('course','product') and create_time>=? then 1 end) today_inquiries,
                count(case when kind='visit' then 1 end) visits
            from trade_inquiry
            """, today));
        totals.putAll(db.one("""
            select count(*) members, count(case when create_time>=? then 1 end) today_members
            from trade_member where del_flag='0'
            """, today));
        boolean canViewOrders = SecurityUtils.hasPermi("business:order:list");
        return AjaxResult.success(Map.of("totals", totals, "trend", trend(today), "plans", plans(),
            "todos", canViewOrders ? todos() : List.of()));
    }

    private List<Map<String,Object>> trend(LocalDate today) {
        var start = today.minusDays(6);
        var values = db.list("""
            select date(create_time) day_key, count(*) n, 'inquiries' metric
            from trade_inquiry where kind in ('course','product') and create_time>=? group by date(create_time)
            union all
            select date(pay_time) day_key, count(*) n, 'registrations' metric
            from trade_order where seat_status='confirmed' and pay_time>=? and
            """ + ACTIVE + " group by date(pay_time)", start, start);
        List<Map<String,Object>> days = new ArrayList<>();
        for (int i=0; i<7; i++) {
            String date = start.plusDays(i).toString();
            long registrations=0, inquiries=0;
            for (var value: values) {
                if (!date.equals(value.get("dayKey"))) continue;
                if ("registrations".equals(value.get("metric"))) registrations=TradeData.number(value,"n");
                else inquiries=TradeData.number(value,"n");
            }
            days.add(Map.of("date",date,"registrations",registrations,"inquiries",inquiries));
        }
        return days;
    }

    private List<Map<String,Object>> plans() {
        return db.list("""
            select s.id,c.name,s.schedule_name,s.start_date,s.start_time,s.capacity,s.enrolled_count,s.mock_count,
                (select count(*) from trade_order o where o.schedule_id=s.id and o.seat_status='confirmed'
                 and o.del_flag='0' and o.pay_method<>'mock') registrations
            from biz_course_schedule s join biz_course c on c.id=s.course_id
            join biz_course_category k on k.code=c.category
            where s.del_flag='0' and c.del_flag='0' and k.del_flag='0'
            and (s.enrolled_count+s.mock_count>0 or (s.enrollment_open=1 and c.status='1' and k.status='1'))
            and timestamp(s.start_date,coalesce(s.start_time,'23:59:59'))>timestampadd(hour,8,utc_timestamp())
            order by s.start_date,s.start_time,s.id limit 5
            """);
    }

    private List<Map<String,Object>> todos() {
        return db.list("""
            select 'order' section,id,item_name,
                if(pay_status='refunding',pay_status,order_status) status,pay_method,update_time
            from trade_order where del_flag='0' and (pay_status='refunding'
              or (pay_status='paid' and order_status in ('pending_confirm','pending_delivery')))
            union all
            select 'inquiry',t.id,t.item_name,t.status,null,t.update_time from trade_inquiry t
            where t.status='pending' or (t.status='callback' and
              (select e.next_time from trade_event e where e.subject='inquiry' and e.target_id=t.id
               and e.action='联系跟进' order by e.id desc limit 1)<=now())
            order by update_time desc,id desc limit 5
            """);
    }
}
