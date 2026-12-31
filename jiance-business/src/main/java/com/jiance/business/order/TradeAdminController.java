package com.jiance.business.order;

import com.jiance.business.report.BusinessSheet;
import com.jiance.business.inquiry.VisitService;
import com.jiance.common.annotation.Log;
import com.jiance.common.enums.BusinessType;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import static com.jiance.business.report.BusinessSheet.*;
import static com.jiance.business.order.TradeData.*;
import static com.jiance.common.core.domain.AjaxResult.success;
import com.alibaba.fastjson2.JSON;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import java.util.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
public class TradeAdminController {
    public record Action(String note,String status,String nextTime) {}
    private final TradeData db;
    private final OrderService orders;
    private final OfflineOrders offline;

    private final VisitService visits;
    private final ClassAssignmentService assignments;

    static final String CAN_ASSIGN = "@ss.hasPermi('business:order:handle') and @ss.hasPermi('business:order:list') and "
        + "@ss.hasPermi('business:scope:course') and @ss.hasPermi('business:course:schedule:list')";

    @PostMapping("/order/assign")
    @PreAuthorize(CAN_ASSIGN)
    @Log(title="分配班级",businessType=BusinessType.UPDATE,isSaveRequestData=false)
    public AjaxResult assign(@RequestBody ClassAssignmentService.Assignment request) {
        assignments.change(request, false, SecurityUtils.getUsername());
        return success();
    }

    @PostMapping("/order/transfer")
    @PreAuthorize(CAN_ASSIGN)
    @Log(title="学员调班",businessType=BusinessType.UPDATE,isSaveRequestData=false)
    public AjaxResult transfer(@RequestBody ClassAssignmentService.Transfer request) {
        assignments.transfer(request, SecurityUtils.getUsername());
        return success();
    }

    @PostMapping("/order/unassign")
    @PreAuthorize(CAN_ASSIGN)
    @Log(title="取消排班",businessType=BusinessType.UPDATE,isSaveRequestData=false)
    public AjaxResult unassign(@RequestBody ClassAssignmentService.Assignment request) {
        assignments.change(request, true, SecurityUtils.getUsername());
        return success();
    }

    public TradeAdminController(TradeData db,OrderService orders,OfflineOrders offline,VisitService visits,ClassAssignmentService assignments) {
        this.assignments=assignments;
        this.visits=visits;
        this.db=db;
        this.orders=orders;
        this.offline=offline;
    }

    /** 历史筛选与可补录项目分开。保留软删除记录，主表已缺失时使用单据快照。 */
    @GetMapping("/order/items")
    @PreAuthorize("@ss.hasPermi('business:order:list')")
    public AjaxResult items() {
        var scope = TradeScope.current();
        var result = new ArrayList<Map<String,Object>>();
        if (scope.courses()) result.addAll(itemOptions("course"));
        if (scope.products()) result.addAll(itemOptions("product"));
        return success(result);
    }

    private List<Map<String,Object>> itemOptions(String type) {
        // type 仅由上方两个固定分支传入。
        return db.list("""
            select ? as type,i.id,i.name,case when i.del_flag<>'0' then 'deleted'
              when i.status='1' then 'online' else 'offline' end as state
            from biz_%1$s i
            union all
            select ?,h.id,coalesce(max(h.name),'历史项目'),'deleted' from (
              select %1$s_id as id,item_name as name from trade_order where biz_type=? and del_flag='0'
              union all select item_id,item_name from trade_inquiry where kind=?
            ) h left join biz_%1$s i on i.id=h.id
            where h.id is not null and i.id is null group by h.id
            order by id desc
            """.formatted(type),type,type,type,type);
    }

    @GetMapping("/order/manual/options")
    @PreAuthorize("@ss.hasPermi('business:order:manual')")
    public AjaxResult options(@RequestParam String type,@RequestParam(defaultValue="") String keyword,
                              @RequestParam(required=false) Long itemId,@RequestParam(required=false) Long scheduleId,
                              @RequestParam(defaultValue="false") boolean historical) {
        requireManual(type,historical);
        return success(offline.options(type,keyword,itemId,scheduleId,historical));
    }

    @PostMapping("/order/manual")
    @PreAuthorize("@ss.hasPermi('business:order:manual')")
    @Log(title="线下订单登记",businessType=BusinessType.INSERT,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult manual(@RequestBody OfflineOrders.Entry body) {
        requireManual(body.type(),body.historical());
        return success(offline.create(body,SecurityUtils.getUsername()));
    }

    @PostMapping("/order/manual/{id}/amount")
    @PreAuthorize("@ss.hasPermi('business:order:manual')")
    @Log(title="补录实收金额",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult amount(@PathVariable long id,@RequestBody OfflineOrders.Receipt receipt) {
        offline.recordAmount(id,receipt,SecurityUtils.getUsername());
        return success();
    }

    private void requireManual(String type, boolean historical) {
        TradeScope.current().require(type);
        if (historical && !SecurityUtils.hasPermi("business:order:history"))
            throw new ServiceException("没有历史补录权限",403);
    }

    @PostMapping("/order/{id}/void")
    @PreAuthorize("@ss.hasPermi('business:order:void')")
    @Log(title="撤销补录",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult revoke(@PathVariable long id,@RequestBody Action body) {
        offline.close(id,body.note(),SecurityUtils.getUsername(),false);
        return success();
    }

    @PostMapping("/order/{id}/offline-refund")
    @PreAuthorize("@ss.hasPermi('business:order:refund') and @ss.hasPermi('business:order:manual')")
    @Log(title="线下退款登记",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult recordRefund(@PathVariable long id,@RequestBody Action body) {
        offline.close(id,body.note(),SecurityUtils.getUsername(),true);
        return success();
    }

    @GetMapping("/{kind:course|product}/{id}/impact")
    @PreAuthorize("@ss.hasPermi('business:' + #kind + ':edit') or (#kind == 'product' and @ss.hasPermi('business:product:publish'))")
    public AjaxResult impact(@PathVariable String kind,@PathVariable long id) {
        String column=kind.equals("course")?"course_id":"product_id";
        long pending=db.count("select count(*) from trade_order where "+column+
            "=? and order_status not in ('completed','refunded','closed','voided')",id);
        long banners=db.count("select count(*) from cms_banner where del_flag='0' and status='1' and jump_type=? and jump_target=?",
            kind+"_detail",Long.toString(id));
        return success(Map.of("pending",pending,"banners",banners));
    }

    private String table(String kind) {
        return switch (kind) {
            case "order" -> "trade_order";
            case "inquiry" -> "trade_inquiry";
            default -> throw new ServiceException("记录不存在",404);
        };
    }

    /** 提醒随最新联系记录变化。只返回当前人员可处理的订单汇总，不传客户资料。 */
    @GetMapping("/order/contact-reminder")
    @PreAuthorize("@ss.hasPermi('business:order:list') and @ss.hasPermi('business:order:query') and @ss.hasPermi('business:order:follow')")
    public AjaxResult contactReminder() {
        var scope=TradeScope.current();
        return success(db.one("""
            select count(*) total, count(case when t.pay_method='mock' then 1 end) mock_count,
                coalesce(max(case when e.id is null then t.id end),0) latest_id,
                count(e.id) due_count
            from trade_order
            """+TradeTasks.followJoin("order")+"where t.del_flag='0' and "+scope.orders("t.")+" and "+TradeTasks.ORDER_CONTACT));
    }

    @GetMapping("/agenda")
    @PreAuthorize("@ss.hasAnyPermi('business:order:list,business:course:schedule:list')")
    public AjaxResult agenda(@RequestParam String month) {
        java.time.YearMonth period;
        try { period = java.time.YearMonth.parse(month); }
        catch (java.time.DateTimeException e) { throw new ServiceException("请选择有效月份", 400); }
        var start = period.atDay(1);
        var end = start.plusMonths(1);
        var events = new ArrayList<Map<String,Object>>();
        if (SecurityUtils.hasPermi("business:course:schedule:list")) {
            events.addAll(db.list("""
                select 'class' kind,s.id,s.schedule_name title,date(l.starts_at) event_date,time(l.starts_at) event_time,
                       time(l.ends_at) event_end,s.location,s.capacity,s.enrolled_count+s.mock_count occupied,
                       if(l.starts_at=timestamp(s.start_date,s.start_time),'first','lesson') phase
                  from biz_schedule_lesson l join biz_course_schedule s on s.id=l.schedule_id
                 where s.del_flag='0' and l.starts_at>=? and l.starts_at<?
                union all
                select 'class',s.id,s.schedule_name,s.start_date,s.start_time,null,s.location,
                       s.capacity,s.enrolled_count+s.mock_count,if(s.enroll_status='archived','archived','unplanned')
                  from biz_course_schedule s
                 where s.del_flag='0' and s.start_date>=? and s.start_date<?
                   and not exists (select 1 from biz_schedule_lesson l where l.schedule_id=s.id)
                """, start, end, start, end));
        }
        if (SecurityUtils.hasPermi("business:order:list") && SecurityUtils.hasPermi("business:scope:visit")) {
            events.addAll(db.list("""
                select 'visit' kind,id,name title,coalesce(date(reception_time),visit_date) event_date,
                    time(reception_time) event_time,status
                from trade_inquiry where kind='visit' and status in ('pending','confirmed','arrived')
                    and coalesce(date(reception_time),visit_date)>=? and coalesce(date(reception_time),visit_date)<?
                """, start, end));
        }
        return success(events);
    }

    @GetMapping("/{kind:order|inquiry}/list")
    @PreAuthorize("@ss.hasPermi('business:order:list')")
    @SuppressWarnings("unchecked")
    public AjaxResult list(@PathVariable String kind,@RequestParam Map<String,String> q,
                           @RequestParam(defaultValue="1") int pageNum,@RequestParam(defaultValue="10") int pageSize) {
        var query=query(kind,q);
        var result=db.page(query.fields(),query.from(),query.filter(),query.orderBy(),pageNum,pageSize);
        ((List<Map<String,Object>>)result.get("rows")).forEach(r -> {
            r.put("phone", mask(r.get("phone")));
            maskFields(r,"buyerRemark");
        });
        return result;
    }

    private record Query(String fields,String from,Filter filter,String orderBy) {}

    private Query query(String kind,Map<String,String> q) {
        boolean order=kind.equals("order");
        var scope=TradeScope.current();
        Filter f=new Filter().equal("t.member_id",q.get("memberId")).equal("e.actor",q.get("actor"));
        f.where(order?scope.orders("t."):scope.inquiries("t."));
        if ("1".equals(q.get("unlinked"))) f.where("t.member_id is null");
        if (!q.getOrDefault("itemId","").isBlank()) {
            String type=q.get("type");
            if (!"course".equals(type) && !"product".equals(type)) throw new ServiceException("请选择课程或商品",400);
            scope.require(type);
            f.equal(!order?"t.item_id":"course".equals(type)?"t.course_id":"t.product_id",q.get("itemId"));
        }
        if (order) {
            f.where("t.del_flag='0'").equal("t.historical",q.get("historical")).equal("t.pay_method",q.get("method"));
            if ("1".equals(q.get("todo"))) f.where(TradeTasks.ORDER_TODO);
            if ("change".equals(q.get("reply"))) f.where("j.reply='change' and t.pay_status='paid' and t.order_status='scheduled'");
            if ("waiting".equals(q.get("reply")) || "accepted".equals(q.get("reply")))
                f.where("t.order_status='scheduled' and t.pay_status='paid'").equal("j.reply",q.get("reply"));
            if (!q.getOrDefault("preference","").isBlank()) f.equal("j.preference",CourseJourney.preference(q.get("preference")));
            if ("1".equals(q.get("contact"))) f.where(TradeTasks.ORDER_CONTACT);
            if ("1".equals(q.get("unassigned")))
                f.where(TradeTasks.UNASSIGNED);
            if ("followed".equals(q.get("queue"))) f.where(TradeTasks.FOLLOWED);
            if ("noPlan".equals(q.get("queue"))) f.where(TradeTasks.NO_PLAN);
            f.search(q.get("keyword"),"t.student_name","t.student_phone","t.order_no","t.item_name","t.schedule_name","p.schedule_name","t.member_id")
                .equal("t.order_status",q.get("status")).equal("t.pay_status",q.get("pay"))
                .equal("t.biz_type",q.get("type")).equal("t.schedule_id",q.get("scheduleId"));
        } else {
            if ("1".equals(q.get("consult"))) f.where("t.kind in ('course','product')");
            if ("1".equals(q.get("todo"))) f.where(TradeTasks.INQUIRY_TODO);
            f.search(q.get("keyword"),"t.name","t.phone","t.item_name","t.member_id").equal("t.status",q.get("status"))
                .equal("t.kind",q.get("type"));
        }
        boolean visits = !order && "visit".equals(q.get("type"));
        String date=order?"coalesce(t.pay_time,t.create_time)": visits ? "coalesce(t.reception_time,t.visit_date)" : "t.create_time";
        if (!q.getOrDefault("from","").isBlank()) f.where(date+">=?",q.get("from"));
        if (!q.getOrDefault("to","").isBlank()) f.where(date+"<date_add(?,interval 1 day)",q.get("to"));
        if ("1".equals(q.get("due"))) f.where(order?TradeTasks.ORDER_DUE:TradeTasks.INQUIRY_DUE);
        String fields=order?"""
            t.order_no,t.biz_type,t.historical,t.student_name as name,t.student_phone as phone,t.amount_fen,t.paid_fen,t.expire_time,
            j.preference,j.reply,date_add(t.pay_time,interval j.contact_hours hour) contact_by,t.buyer_remark,t.course_id,t.schedule_id,coalesce(p.schedule_name,t.schedule_name) schedule_name,
            coalesce(p.start_date,t.start_date) start_date,t.pay_method,t.pay_status,t.order_status,t.pay_time,t.refund_time,t.close_time,
            """+"case when "+TradeTasks.FIRST_CONTACT+" then 'first_contact' when "+TradeTasks.ORDER_DUE+
            " then 'callback' end as contact_task,":"t.kind,t.name,t.phone,t.status,t.visit_date,t.reception_time,t.visit_version,";
        String from=table(kind)+TradeTasks.followJoin(kind);
        if (order) from+=" left join trade_course_journey j on j.order_id=t.id left join biz_course_schedule p on p.id=t.schedule_id and t.order_status<>'completed' ";
        return new Query(fields+"t.id,t.member_id,t.item_name,t.create_time,e.actor,e.next_time",from,f,date+("1".equals(q.get("unassigned")) || visits ? " asc" : " desc")+",t.id desc");
    }

    @PostMapping("/{kind:order|inquiry}/export")
    @PreAuthorize("@ss.hasPermi('business:order:list') and @ss.hasPermi('business:' + #kind + ':export')")
    @Log(title="导出订单或联系申请",businessType=BusinessType.EXPORT,isSaveRequestData=false)
    public void export(@PathVariable String kind,@RequestParam Map<String,String> q,HttpServletResponse response) throws IOException {
        var query=query(kind,q);
        if ("order".equals(kind)) {
            try (var sheet=new BusinessSheet("交易订单","订单号","类型","项目","班期","姓名","联系电话","收款方式","订单金额（元）",
                    "实收（元）","支付状态","办理状态","跟进人","创建时间","收款时间","退款时间","撤销时间","客户 ID","历史补录")) {
                db.scan(query.fields(),query.from(),query.filter(),query.orderBy(),r -> {
                    boolean received=!"mock".equals(r.get("payMethod")) && Set.of("paid","refunding").contains(r.get("payStatus"));
                    sheet.append(r.get("orderNo"),label(r.get("bizType")),r.get("itemName"),r.get("scheduleName"),
                        r.get("name"),mask(r.get("phone")),label(r.get("payMethod")),yuan(r.get("amountFen")),
                        r.get("paidFen")==null?null:yuan(received?r.get("paidFen"):0),label(r.get("payStatus")),label(r.get("orderStatus")),
                        r.get("actor"),r.get("createTime"),r.get("payTime"),r.get("refundTime"),r.get("closeTime"),Objects.toString(r.get("memberId"),""),
                        Boolean.TRUE.equals(r.get("historical")) || "1".equals(String.valueOf(r.get("historical")))?"是":"否");
                });
                sheet.write(response);
            }
        } else {
            try (var sheet=new BusinessSheet("联系申请","申请 ID","类型","项目","姓名","联系电话","需求","状态",
                    "预约日期","接待时间","接待地址","接待说明","跟进人","回访时间","创建时间","客户 ID")) {
                db.scan(query.fields()+",t.detail,t.reception_address,t.reception_note",query.from(),query.filter(),query.orderBy(),r -> sheet.append(
                    r.get("id").toString(),label(r.get("kind")),r.get("itemName"),r.get("name"),mask(r.get("phone")),
                    r.get("detail"),"visit".equals(r.get("kind")) && "pending".equals(r.get("status"))?"待确认":label(r.get("status")),
                    r.get("visitDate"),r.get("receptionTime"),r.get("receptionAddress"),r.get("receptionNote"),
                    r.get("actor"),r.get("nextTime"),r.get("createTime"),Objects.toString(r.get("memberId"),"")));
                sheet.write(response);
            }
        }
    }

    private Map<String,Object> find(String kind,long id,boolean lock) {
        var row=db.one("select * from "+table(kind)+" where id=?"+("order".equals(kind)?" and del_flag='0'":"")+
            (lock?" for update":""),id);
        if (row==null) throw new ServiceException("记录不存在",404);
        TradeScope.current().require(row.get("order".equals(kind)?"bizType":"kind"));
        return row;
    }

    @GetMapping("/{kind:order|inquiry}/{id}")
    @PreAuthorize("@ss.hasPermi('business:order:query')")
    public AjaxResult detail(@PathVariable String kind,@PathVariable long id) {
        var row=find(kind,id,false);
        row.remove("requestKey");
        if (row.get("memberId")!=null && SecurityUtils.hasPermi("business:customer:query")) {
            row.put("customerArchived",db.count("select count(*) from trade_member where id=? and del_flag='0'",
                row.get("memberId"))==0);
        }
        if ("order".equals(kind)) {
            CourseJourney.details(db,row,id,true);
            row.put("name",row.remove("studentName"));
            row.put("phone",row.remove("studentPhone"));
            row.put("snapshot",JSON.parseObject((String)row.get("snapshot")));
            if (row.get("scheduleId")!=null && !"completed".equals(row.get("orderStatus"))) row.put("current",db.one(
                "select start_date,start_time,location,schedule_name,version,timestamp(start_date,start_time)>timestampadd(hour,8,utc_timestamp()) as future from biz_course_schedule where id=?",row.get("scheduleId")));
        }
        if ("inquiry".equals(kind)) {
            var linked=db.one("select id,order_no from trade_order where source_inquiry_id=?",id);
            if (linked!=null) row.put("linkedOrder",linked);
        }
        row.put("phone",mask(row.get("phone")));
        maskFields(row,"buyerRemark","detail","deliveryNote");
        // 改期表单复用接待说明，向办理人员保留原文，防止把脱敏结果写回。
        if ("visit".equals(row.get("kind")) && !SecurityUtils.hasPermi("business:order:visit"))
            maskFields(row,"receptionNote","receptionAddress");
        var events=db.list("select actor,action,detail,next_time,create_time from trade_event where subject=? and target_id=? order by id desc",kind,id);
        events.forEach(event -> maskFields(event,"detail"));
        row.put("events",events);
        return success(row);
    }

    @PostMapping("/{kind:order|inquiry}/{id}/phone")
    @PreAuthorize("@ss.hasPermi('business:order:phone')")
    public AjaxResult phone(@PathVariable String kind,@PathVariable long id) {
        var row=find(kind,id,false);
        db.event(kind,id,(Long)row.get("memberId"),SecurityUtils.getUsername(),"查看电话","");
        return success(Map.of("phone",row.get(kind.equals("order")?"studentPhone":"phone")));
    }

    @PostMapping("/inquiry/{id}/visit")
    @PreAuthorize("@ss.hasPermi('business:order:visit') and @ss.hasPermi('business:scope:visit')")
    @Log(title="到访安排",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult visit(@PathVariable long id,@RequestBody VisitService.Arrangement body) {
        visits.arrange(id,body,SecurityUtils.getUsername());
        return success();
    }

    @PostMapping("/{kind:order|inquiry}/{id}/follow")
    @PreAuthorize("@ss.hasPermi('business:order:follow')")
    @Transactional
    public AjaxResult follow(@PathVariable String kind,@PathVariable long id,@RequestBody Action body) {
        var row=find(kind,id,true);
        if (kind.equals("order") && (!OrderService.fulfillable(row) || "completed".equals(row.get("orderStatus"))))
            throw new ServiceException("订单当前状态不支持跟进",409);
        String note=required(body.note(),500,"联系结果");
        String next=clean(body.nextTime(),19);
        if (!next.isBlank()) {
            try {
                if (!LocalDateTime.parse(next.replace(' ','T')).isAfter(LocalDateTime.now(ZoneId.of("Asia/Shanghai"))))
                    throw new ServiceException("下次回访时间应晚于当前时间",400);
            } catch (java.time.DateTimeException ex) {
                throw new ServiceException("请选择回访时间",400);
            }
        }
        if (kind.equals("inquiry")) {
            if ("visit".equals(row.get("kind"))) throw new ServiceException("请在接待安排中办理预约",409);
            if ("closed".equals(row.get("status"))) throw new ServiceException("申请已结束");
            if (!Set.of("contacted","callback","closed").contains(clean(body.status(),20))) throw new ServiceException("请选择跟进状态");
            if ("callback".equals(body.status()) && next.isBlank()) throw new ServiceException("请选择回访时间");
            if (!"callback".equals(body.status())) next="";
            db.update("update trade_inquiry set status=? where id=?",body.status(),id);
        }
        db.event(kind,id,(Long)row.get("memberId"),SecurityUtils.getUsername(),"联系跟进",note,next.isBlank()?null:next);
        return success();
    }

    @PostMapping("/order/{id}/{action:schedule|complete|approve|reject}")
    @PreAuthorize("@ss.hasPermi((#action == 'approve' or #action == 'reject') ? 'business:order:refund' : 'business:order:handle')")
    public AjaxResult handle(@PathVariable long id,@PathVariable String action,@RequestBody Action body) {
        orders.handle(id,action,body.note(),SecurityUtils.getUsername());
        return success();
    }
}
