package com.jiance.business.order;

import com.jiance.business.report.BusinessSheet;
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

    public TradeAdminController(TradeData db,OrderService orders,OfflineOrders offline) {
        this.db=db;
        this.orders=orders;
        this.offline=offline;
    }

    @GetMapping("/order/manual/options")
    @PreAuthorize("@ss.hasPermi('business:order:manual')")
    public AjaxResult options(@RequestParam String type,@RequestParam(defaultValue="") String keyword,
                              @RequestParam(required=false) Long itemId) {
        return success(offline.options(type,keyword,itemId));
    }

    @PostMapping("/order/manual")
    @PreAuthorize("@ss.hasPermi('business:order:manual')")
    public AjaxResult manual(@RequestBody OfflineOrders.Entry body) {
        return success(offline.create(body,SecurityUtils.getUsername()));
    }

    @PostMapping("/order/{id}/void")
    @PreAuthorize("@ss.hasPermi('business:order:void')")
    public AjaxResult revoke(@PathVariable long id,@RequestBody Action body) {
        offline.close(id,body.note(),SecurityUtils.getUsername(),false);
        return success();
    }

    @PostMapping("/order/{id}/offline-refund")
    @PreAuthorize("@ss.hasPermi('business:order:refund') and @ss.hasPermi('business:order:manual')")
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
        long schedules=kind.equals("course")?db.count(
            "select count(*) from biz_course_schedule where del_flag='0' and course_id=? and enrollment_open=1",id):0;
        return success(Map.of("pending",pending,"banners",banners,"schedules",schedules));
    }

    private String table(String kind) {
        return switch (kind) {
            case "order" -> "trade_order";
            case "inquiry" -> "trade_inquiry";
            default -> throw new ServiceException("记录不存在",404);
        };
    }

    @GetMapping("/{kind:order|inquiry}/list")
    @PreAuthorize("@ss.hasPermi('business:order:list')")
    @SuppressWarnings("unchecked")
    public AjaxResult list(@PathVariable String kind,@RequestParam Map<String,String> q,
                           @RequestParam(defaultValue="1") int pageNum,@RequestParam(defaultValue="10") int pageSize) {
        var query=query(kind,q);
        var result=db.page(query.fields(),query.from(),query.filter(),"t.id desc",pageNum,pageSize);
        ((List<Map<String,Object>>)result.get("rows")).forEach(r -> r.put("phone", mask(r.get("phone"))));
        return result;
    }

    private record Query(String fields,String from,Filter filter) {}

    private Query query(String kind,Map<String,String> q) {
        boolean order=kind.equals("order");
        Filter f=new Filter().equal("t.member_id",q.get("memberId")).equal("e.actor",q.get("actor"));
        if (order) {
            f.where("t.del_flag='0'").equal("t.pay_method",q.get("method"));
            if ("1".equals(q.get("todo"))) f.where("(t.pay_status='refunding' or (t.pay_status='paid' and t.order_status in ('pending_confirm','pending_delivery')))");
            f.search(q.get("keyword"),"t.student_name","t.student_phone","t.order_no","t.item_name","t.schedule_name","t.member_id")
                .equal("t.order_status",q.get("status")).equal("t.pay_status",q.get("pay"))
                .equal("t.biz_type",q.get("type")).equal("t.schedule_id",q.get("scheduleId"));
        } else {
            f.search(q.get("keyword"),"t.name","t.phone","t.item_name","t.member_id").equal("t.status",q.get("status"))
                .equal("t.kind",q.get("type"));
        }
        String date=order?"t.pay_time":"t.create_time";
        if (!q.getOrDefault("from","").isBlank()) f.where(date+">=?",q.get("from"));
        if (!q.getOrDefault("to","").isBlank()) f.where(date+"<date_add(?,interval 1 day)",q.get("to"));
        if ("1".equals(q.get("due"))) f.where("e.next_time is not null and e.next_time<=now() and " +
            (order ? "t.order_status not in ('completed','voided','closed','refunded')" : "t.status='callback'"));
        String fields=order?"""
            t.order_no,t.biz_type,t.student_name as name,t.student_phone as phone,t.amount_fen,t.paid_fen,t.expire_time,
            t.schedule_name,t.start_date,t.pay_method,t.pay_status,t.order_status,t.pay_time,t.refund_time,t.close_time,
            """:"t.kind,t.name,t.phone,t.status,t.visit_date,";
        String from=table(kind)+" t left join trade_event e on e.id=(select max(id) from trade_event where subject='"
            +kind+"' and target_id=t.id and action='联系跟进')";
        return new Query(fields+"t.id,t.member_id,t.item_name,t.create_time,e.actor,e.next_time",from,f);
    }

    @PostMapping("/{kind:order|inquiry}/export")
    @PreAuthorize("@ss.hasPermi('business:order:list') and @ss.hasPermi('business:' + #kind + ':export')")
    @Log(title="导出订单或联系申请",businessType=BusinessType.EXPORT,isSaveRequestData=false)
    public void export(@PathVariable String kind,@RequestParam Map<String,String> q,HttpServletResponse response) throws IOException {
        var query=query(kind,q);
        if ("order".equals(kind)) {
            try (var sheet=new BusinessSheet("交易订单","订单号","类型","项目","班期","姓名","联系电话","收款方式","订单金额（元）",
                    "实收（元）","支付状态","办理状态","跟进人","创建时间","收款时间","退款时间","撤销时间")) {
                db.scan(query.fields(),query.from(),query.filter(),"t.id desc",r -> {
                    boolean received=!"mock".equals(r.get("payMethod")) && Set.of("paid","refunding").contains(r.get("payStatus"));
                    sheet.append(r.get("orderNo"),label(r.get("bizType")),r.get("itemName"),r.get("scheduleName"),
                        r.get("name"),mask(r.get("phone")),label(r.get("payMethod")),yuan(r.get("amountFen")),
                        yuan(received?r.get("paidFen"):0),label(r.get("payStatus")),label(r.get("orderStatus")),
                        r.get("actor"),r.get("createTime"),r.get("payTime"),r.get("refundTime"),r.get("closeTime"));
                });
                sheet.write(response);
            }
        } else {
            try (var sheet=new BusinessSheet("联系申请","申请 ID","类型","项目","姓名","联系电话","需求","状态",
                    "预约日期","跟进人","回访时间","创建时间")) {
                db.scan(query.fields()+",t.detail",query.from(),query.filter(),"t.id desc",r -> sheet.append(
                    r.get("id").toString(),label(r.get("kind")),r.get("itemName"),r.get("name"),mask(r.get("phone")),
                    r.get("detail"),label(r.get("status")),r.get("visitDate"),r.get("actor"),r.get("nextTime"),r.get("createTime")));
                sheet.write(response);
            }
        }
    }

    private Map<String,Object> find(String kind,long id,boolean lock) {
        var row=db.one("select * from "+table(kind)+" where id=?"+(lock?" for update":""),id);
        if (row==null) throw new ServiceException("记录不存在",404);
        return row;
    }

    @GetMapping("/{kind:order|inquiry}/{id}")
    @PreAuthorize("@ss.hasPermi('business:order:query')")
    public AjaxResult detail(@PathVariable String kind,@PathVariable long id) {
        var row=find(kind,id,false);
        row.remove("requestKey");
        if ("order".equals(kind)) {
            row.put("name",row.remove("studentName"));
            row.put("phone",row.remove("studentPhone"));
            row.put("snapshot",JSON.parseObject((String)row.get("snapshot")));
            if (row.get("scheduleId")!=null) row.put("current",db.one(
                "select start_date,start_time,location,schedule_name from biz_course_schedule where id=?",row.get("scheduleId")));
        }
        if ("inquiry".equals(kind)) {
            var linked=db.one("select id,order_no from trade_order where source_inquiry_id=?",id);
            if (linked!=null) row.put("linkedOrder",linked);
        }
        row.put("phone",mask(row.get("phone")));
        row.put("events",db.list("select actor,action,detail,next_time,create_time from trade_event where subject=? and target_id=? order by id desc",kind,id));
        return success(row);
    }

    @PostMapping("/{kind:order|inquiry}/{id}/phone")
    @PreAuthorize("@ss.hasPermi('business:order:phone')")
    public AjaxResult phone(@PathVariable String kind,@PathVariable long id) {
        var row=find(kind,id,false);
        db.event(kind,id,(Long)row.get("memberId"),SecurityUtils.getUsername(),"查看电话","");
        return success(Map.of("phone",row.get(kind.equals("order")?"studentPhone":"phone")));
    }

    @PostMapping("/{kind:order|inquiry}/{id}/follow")
    @PreAuthorize("@ss.hasPermi('business:order:follow')")
    @Transactional
    public AjaxResult follow(@PathVariable String kind,@PathVariable long id,@RequestBody Action body) {
        var row=find(kind,id,true);
        if (kind.equals("order") && (!"paid".equals(row.get("payStatus")) || "completed".equals(row.get("orderStatus"))))
            throw new ServiceException("订单当前状态不支持跟进",409);
        String note=required(body.note(),500,"联系结果");
        String next=clean(body.nextTime(),19);
        if (!next.isBlank()) {
            try {
                LocalDateTime.parse(next.replace(' ','T'));
            } catch (java.time.DateTimeException ex) {
                throw new ServiceException("请选择回访时间",400);
            }
        }
        if (kind.equals("inquiry")) {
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
