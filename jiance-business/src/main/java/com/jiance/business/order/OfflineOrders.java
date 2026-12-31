package com.jiance.business.order;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.jiance.business.course.dto.StrictInteger;
import com.jiance.business.course.mapper.BizCourseMapper;
import com.jiance.business.course.mapper.BizCourseScheduleMapper;
import com.jiance.business.customer.Contact;
import com.jiance.business.product.ProductService;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.jiance.business.order.TradeData.*;

@Service
public class OfflineOrders {
    public record Entry(String requestKey, String type, Long itemId, Long scheduleId, Integer version,
        Integer scheduleVersion, Long memberId, Integer profileVersion, String name, String phone,
        @JsonDeserialize(using=StrictInteger.class) Integer amountFen, String receivedAt, String remark,
        Long inquiryId, boolean counted, boolean historical, boolean completed) {}
    public record Receipt(@JsonDeserialize(using=StrictInteger.class) Integer amountFen, String receivedAt) {}
    private static final Set<String> OPEN = Set.of("pending_schedule", "pending_confirm", "pending_delivery", "scheduled");
    private record Sale(String name, int version, String scheduleName, Object date, Object time, String location,
                        String teachingMode, JSONObject snapshot) {}
    private static final String LEGACY = """
        (s.enrolled_count - (select count(*) from trade_order t where t.schedule_id=s.id and t.seat_status='confirmed'
        and t.pay_method<>'mock' and t.del_flag='0'))
        """;
    private final TradeData db;
    private final BizCourseMapper courses;
    private final BizCourseScheduleMapper schedules;
    private final ProductService products;

    public OfflineOrders(TradeData db, BizCourseMapper courses, BizCourseScheduleMapper schedules,
                         ProductService products) {
        this.db=db;
        this.courses=courses;
        this.schedules=schedules;
        this.products=products;
    }

    public List<Map<String,Object>> options(String type, String keyword, Long itemId, Long scheduleId, boolean historical) {
        String term = "%" + clean(keyword,100) + "%";
        if ("product".equals(type)) {
            return db.list("""
                select id item_id,name,price_fen,price_label,sale_version version,status from biz_product
                where (status='1' or ?) and del_flag='0' and name like ? and (? is null or id=?)
                order by sort_order,id desc limit 50
                """,historical,term,itemId,itemId);
        }
        if (!"course".equals(type)) throw new ServiceException("请选择项目类型",400);
        // 日常收款只选课程。历史补录和已有占位的名单仍需定位原班期。
        if (!historical && scheduleId==null) {
            return db.list("""
                select c.id item_id,c.name,c.price_fen,c.sale_version version,c.status
                from biz_course c join biz_course_category k on c.category=k.code
                where c.status='1' and c.del_flag='0' and k.status='1' and k.del_flag='0'
                  and c.name like ? and (? is null or c.id=?)
                order by c.sort_order,c.id limit 100
                """,term,itemId,itemId);
        }
        return db.list("""
            select c.id item_id,c.name,c.price_fen,c.sale_version version,s.sale_version schedule_version,
              s.id schedule_id,s.schedule_name,s.start_date,s.start_time,s.location,c.status,
              s.capacity-s.mock_count-s.enrolled_count remaining,
              (? and timestamp(s.start_date,coalesce(s.start_time,'23:59:59'))<=timestampadd(hour,8,utc_timestamp())
                and s.capacity>s.mock_count+s.enrolled_count) available,
            """ + LEGACY + """
              unmatched from biz_course_schedule s join biz_course c on c.id=s.course_id
              join biz_course_category k on c.category=k.code
            where ((c.status='1' and k.status='1' and s.enroll_status<>'archived') or ?) and c.del_flag='0' and k.del_flag='0' and s.del_flag='0'
              and (c.name like ? or s.schedule_name like ? or s.location like ?) and (? is null or c.id=?)
              and (? is null or s.id=?)
            having available=1 or unmatched>0
            order by available desc, case when ? then s.start_date end desc, s.start_date>=curdate() desc, s.start_date,s.id limit 100
            """,historical,historical,term,term,term,itemId,itemId,scheduleId,scheduleId,historical);
    }

    static LocalDateTime received(String value, LocalDateTime now) {
        if (value==null || value.isBlank()) return now;
        try {
            LocalDateTime at=LocalDateTime.parse(value.replace(' ','T'));
            if (at.isAfter(now) || at.getYear()<1000) throw new ServiceException("收款时间不能晚于现在",400);
            return at;
        } catch (java.time.DateTimeException e) {
            throw new ServiceException("请选择有效的收款时间",400);
        }
    }

    private static LocalDateTime paymentTime(Receipt receipt, boolean historical, LocalDateTime now) {
        if (receipt.amountFen()==null || receipt.amountFen()<=0)
            throw new ServiceException("实收金额必须大于零",400);
        if (historical && (receipt.receivedAt()==null || receipt.receivedAt().isBlank()))
            throw new ServiceException("历史订单请填写原收款时间",400);
        return received(receipt.receivedAt(),now);
    }

    private Sale load(Entry body, Contact contact) {
        if ("product".equals(body.type())) {
            if (body.counted() || body.scheduleId()!=null) throw new ServiceException("商品无需选择班期",400);
            var product=products.detail(body.itemId(),body.historical(),true);
            var snapshot=new JSONObject();
            for (String key: List.of("specs","unit","deliveryDesc")) snapshot.put(key,product.get(key));
            if (Objects.toString(snapshot.get("unit"),"").isBlank()) snapshot.put("unit","份");
            return new Sale((String)product.get("name"),(int)number(product,"saleVersion"),null,null,null,null,null,snapshot);
        }
        if (!"course".equals(body.type())) throw new ServiceException("请选择课程",400);
        var course=courses.lockCourse(body.itemId());
        if (course==null || (!body.historical() && !"1".equals(course.getStatus()))) throw new ServiceException("该课程已下架",409);
        if (!body.historical() && !body.counted()) {
            if (body.scheduleId()!=null || body.scheduleVersion()!=null)
                throw new ServiceException("请按课程登记收款，再到开班计划分配学员",409);
            var details=new JSONObject();
            details.put("category",course.getCategory());
            details.put("hours",course.getHoursDesc());
            details.put("trainingDays",course.getTrainingDays());
            return new Sale(course.getName(),course.getSaleVersion(),null,null,null,null,course.getTeachingMode(),details);
        }
        if (body.scheduleId()==null) throw new ServiceException("请选择原班期",400);
        var plan=schedules.lockSchedule(body.scheduleId());
        if (plan==null || !body.itemId().equals(plan.getCourseId()) || !Objects.equals(plan.getSaleVersion(),body.scheduleVersion()))
            throw new ServiceException("班期已变化，请重新选择",409);
        if ("archived".equals(plan.getEnrollStatus()) && !body.historical())
            throw new ServiceException("请使用历史补录办理该班期",409);
        if (body.historical()) {
            if (db.count("select count(*) from biz_course_category where code=? and del_flag='0'",course.getCategory())!=1)
                throw new ServiceException("课程类别已删除",409);
            if ((!body.counted() || body.completed()) && db.count("""
                select count(*) from biz_course_schedule where id=?
                and timestamp(start_date,coalesce(start_time,'23:59:59'))<=timestampadd(hour,8,utc_timestamp())
                """,body.scheduleId())!=1)
                throw new ServiceException("未开班只能补全原有名单，不能新增名额或标为完成",409);
        }
        if (db.one("""
            select id from trade_order where schedule_id=? and seat_status in ('held','confirmed')
            and del_flag='0' and (member_id=? or (student_phone=? and student_name=?)) limit 1 for update
            """,body.scheduleId(),body.memberId(),contact.phone(),contact.name())!=null)
            throw new ServiceException("该学员已在本班期报名",409);
        if (body.counted()) {
            if (db.count("select " + LEGACY + " from biz_course_schedule s where s.id=?",body.scheduleId())<=0)
                throw new ServiceException("该班期没有待补录的原有名额",409);
        } else {
            int used=db.update("""
                update biz_course_schedule set enrolled_count=enrolled_count+1,version=version+1
                where id=? and del_flag='0' and enrolled_count+mock_count<capacity and
                timestamp(start_date,coalesce(start_time,'23:59:59'))<=timestampadd(hour,8,utc_timestamp())
                """,body.scheduleId());
            if (used!=1) throw new ServiceException("请核对原班期的时间和剩余名额",409);
        }
        var snapshot=new JSONObject();
        snapshot.put("category",course.getCategory());
        snapshot.put("hours",course.getHoursDesc());
        snapshot.put("trainingDays",course.getTrainingDays());
        snapshot.put("counted",body.counted());
        return new Sale(course.getName(),course.getSaleVersion(),plan.getScheduleName(),plan.getStartDate(),plan.getStartTime(),
            plan.getLocation(),course.getTeachingMode(),snapshot);
    }

    private Map<String,Object> original(String no, Entry request, boolean lock) {
        var row=db.one("select id,order_no,member_id,biz_type,course_id,product_id,schedule_id,paid_fen,pay_method,pay_status,source_inquiry_id,student_phone,student_name from trade_order where order_no=?"+
            (lock?" for update":""),no);
        if (row==null) return null;
        if (!OrderService.fulfillable(row)) throw new ServiceException("该订单已结束，请刷新列表",409);
        if (request.memberId()==null && request.inquiryId()==null) {
            Contact contact=new Contact(request.name(),request.phone());
            if (!contact.name().equals(row.get("studentName")) || !contact.phone().equals(row.get("studentPhone")))
                throw new ServiceException("该补录已保存，请另建订单",409);
        }
        if (!Objects.equals(row.get("sourceInquiryId"),request.inquiryId()) ||
            !Objects.equals(row.get("memberId"),request.memberId()) || !request.type().equals(row.get("bizType")) ||
            !Objects.equals(request.itemId(),row.get(request.type().equals("course")?"courseId":"productId")) ||
            (request.scheduleId()!=null && !Objects.equals(row.get("scheduleId"),request.scheduleId())) ||
            !Objects.equals("unrecorded".equals(row.get("payStatus")) ? null : row.get("paidFen"), request.amountFen()))
            throw new ServiceException("本次补录已保存，请刷新订单列表",409);
        return Map.of("id",row.get("id"),"orderNo",no);
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Map<String,Object> create(Entry body, String actor) {
        if (body.scheduleId()!=null) ClassTimetable.guard(db);
        String key=required(body.requestKey(),64,"请求编号");
        if (body.itemId()==null || body.type()==null) throw new ServiceException("请选择成交项目",400);
        var now=LocalDateTime.now(ZoneId.of("Asia/Shanghai")).withNano(0);
        boolean unrecorded=body.amountFen()==null;
        int amount=unrecorded ? 0 : body.amountFen();
        var time=unrecorded ? null : paymentTime(new Receipt(amount,body.receivedAt()),body.historical(),now);
        if (!body.historical() && body.completed()) throw new ServiceException("只有历史补录可直接登记已完成",400);
        String no="L"+UUID.nameUUIDFromBytes((actor+":"+key).getBytes(StandardCharsets.UTF_8)).toString().replace("-","");
        var existing=original(no,body,false);
        if (existing!=null) return existing;
        String name=body.name(), phone=body.phone();
        int profileVersion=0;
        if (body.memberId()!=null) {
            var member=db.one("select real_name,phone,profile_version from trade_member where id=? and del_flag='0' and status='1' for update",body.memberId());
            if (member==null) throw new ServiceException("用户不存在或已停用",409);
            profileVersion=(int)number(member,"profileVersion");
            if (body.inquiryId()==null) {
                if (!SecurityUtils.hasPermi("business:customer:list")) throw new ServiceException("没有关联用户权限",403);
                if (!Objects.equals(body.profileVersion(),profileVersion)) throw new ServiceException("用户资料已变化，请重新选择",409);
                if (!Objects.toString(member.get("realName"),"").isBlank()) name=(String)member.get("realName");
                if (!Objects.toString(member.get("phone"),"").isBlank()) phone=(String)member.get("phone");
            }
        }
        if (body.inquiryId()!=null) {
            if (!SecurityUtils.hasPermi("business:order:query") || !SecurityUtils.hasPermi("business:order:follow"))
                throw new ServiceException("没有办理意向权限",403);
            var inquiry=db.one("select * from trade_inquiry where id=? for update",body.inquiryId());
            if (inquiry==null || !body.type().equals(inquiry.get("kind")) || !body.itemId().equals(inquiry.get("itemId"))
                || !Objects.equals(body.memberId(),inquiry.get("memberId"))) throw new ServiceException("请重新选择意向记录",409);
            if ("closed".equals(inquiry.get("status"))) {
                var retry=original(no,body,true);
                if (retry!=null) return retry;
                throw new ServiceException("该意向已处理，请刷新",409);
            }
            name=(String)inquiry.get("name");
            phone=(String)inquiry.get("phone");
        }
        Contact contact=new Contact(name,phone);
        contact.requireBoth();
        var retry=original(no,body,true);
        if (retry!=null) return retry;
        var sale=load(body,contact);
        if (!Objects.equals(body.version(),sale.version())) throw new ServiceException("项目信息已变化，请重新选择",409);
        boolean course="course".equals(body.type());
        String status = body.completed() ? "completed" : !course ? "pending_delivery"
            : body.scheduleId() == null ? "pending_schedule" : "pending_confirm";
        try {
            db.update("""
                insert into trade_order(order_no,member_id,request_key,source_inquiry_id,biz_type,course_id,schedule_id,product_id,
                item_name,schedule_name,start_date,start_time,location,teaching_mode,snapshot,sale_version,student_name,student_phone,
                contact_version,confirmed_at,buyer_remark,amount_fen,paid_fen,pay_method,pay_status,order_status,seat_status,expire_time,pay_time,historical)
                values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,now(),?,?,?,'offline',?,?,?,?,?,?)
                """,no,body.memberId(),no,body.inquiryId(),body.type(),course?body.itemId():null,body.scheduleId(),course?null:body.itemId(),
                sale.name(),sale.scheduleName(),sale.date(),sale.time(),sale.location(),sale.teachingMode(),sale.snapshot().toJSONString(),
                sale.version(),contact.name(),contact.phone(),profileVersion,clean(body.remark(),300),amount,amount,
                unrecorded?"unrecorded":"paid",status,
                body.scheduleId()==null?"none":"confirmed",unrecorded?now:time,time,body.historical());
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new ServiceException("该记录已补录，请刷新订单列表",409);
        }
        long id=db.count("select id from trade_order where order_no=?",no);
        if (body.scheduleId()!=null && !body.completed()) ClassTimetable.check(db,body.scheduleId());
        String detail=body.counted()?"使用已统计名额":sale.name();
        db.event("order",id,body.memberId(),actor,body.historical()?"历史补录":"线下补录",
            unrecorded ? detail+" · 金额未登记" : detail);
        if (body.inquiryId()!=null) {
            db.update("update trade_inquiry set status='closed' where id=?",body.inquiryId());
            db.event("inquiry",body.inquiryId(),body.memberId(),actor,"线下成交",no);
        }
        return Map.of("id",id,"orderNo",no);
    }

    private static boolean checkScope(Map<String,Object> order) {
        if (order==null) throw new ServiceException("订单不存在",404);
        TradeScope.current().require(order.get("bizType"));
        boolean history=Boolean.TRUE.equals(order.get("historical")) || "1".equals(String.valueOf(order.get("historical")));
        if (history && !SecurityUtils.hasPermi("business:order:history")) throw new ServiceException("没有历史补录权限",403);
        return history;
    }

    @Transactional
    public void recordAmount(long id, Receipt receipt, String actor) {
        var order=db.one("""
            select member_id,biz_type,historical,pay_method,pay_status,order_status
            from trade_order where id=? and del_flag='0' for update
            """,id);
        boolean history=checkScope(order);
        if (!"offline".equals(order.get("payMethod")) || !"unrecorded".equals(order.get("payStatus"))
            || !(OPEN.contains(order.get("orderStatus")) || "completed".equals(order.get("orderStatus"))))
            throw new ServiceException("只能补录金额未登记的有效线下订单",409);
        var time=paymentTime(receipt,history,LocalDateTime.now(ZoneId.of("Asia/Shanghai")).withNano(0));
        // 只登记收款，不重复占用名额，也不改变跟进、排班或履约状态。
        int changed=db.update("""
            update trade_order set amount_fen=?,paid_fen=?,pay_status='paid',pay_time=?
            where id=? and pay_method='offline' and pay_status='unrecorded' and del_flag='0'
            """,receipt.amountFen(),receipt.amountFen(),time,id);
        if (changed!=1) throw new ServiceException("收款记录已变化，请刷新订单",409);
        db.event("order",id,(Long)order.get("memberId"),actor,"补录实收金额",
            BigDecimal.valueOf(receipt.amountFen(),2).toPlainString()+" 元 · 收款时间 "+time.toString().replace('T',' '));
    }

    @Transactional
    public void close(long id, String reason, String actor, boolean refunded) {
        String note=required(reason,300,refunded?"退款原因":"撤销原因");
        var info=db.one("select schedule_id,source_inquiry_id from trade_order where id=?",id);
        if (info==null) throw new ServiceException("订单不存在",404);
        Long source=(Long)info.get("sourceInquiryId");
        if (source!=null) db.one("select id from trade_inquiry where id=? for update",source);
        if (info.get("scheduleId")!=null) db.one("select id from biz_course_schedule where id=? for update",info.get("scheduleId"));
        var order=db.one("select * from trade_order where id=? and del_flag='0' for update",id);
        boolean history=checkScope(order);
        if (!Objects.equals(info.get("scheduleId"),order.get("scheduleId")))
            throw new ServiceException("排班已变化，请刷新订单",409);
        boolean correction=history && !refunded && "completed".equals(order.get("orderStatus"));
        if (refunded && "unrecorded".equals(order.get("payStatus")))
            throw new ServiceException("请先补录实收金额，再登记退款",409);
        if (!"offline".equals(order.get("payMethod")) || !OrderService.fulfillable(order) ||
            (!correction && !OPEN.contains(order.get("orderStatus"))))
            throw new ServiceException("只能处理未完成的线下订单",409);
        if (order.get("scheduleId")!=null) {
            // 原有席位误录时退回待补名单，学员实际退班时才减少已占数。
            if ((refunded || !JSON.parseObject(order.get("snapshot").toString()).getBooleanValue("counted"))
                && db.update("update biz_course_schedule set enrolled_count=enrolled_count-1,version=version+1 where id=? and enrolled_count>0",order.get("scheduleId"))!=1)
                throw new ServiceException("名额记录异常，请核对",409);
        }
        var member=(Long)order.get("memberId");
        CourseJourney.resolve(db,id,refunded?"refund":"void",actor);
        if (refunded) {
            db.update("""
                update trade_order set order_status='refunded',pay_status='refunded',refund_time=now(),
                seat_status=if(schedule_id is null,'none','released') where id=?
                """,id);
            db.event("order",id,member,actor,"登记线下退款",note);
            return;
        }
        db.update("""
            update trade_order set order_status='voided',pay_status='voided',seat_status=if(schedule_id is null,'none','released'),
            close_time=now(),source_inquiry_id=null where id=?
            """,id);
        if (source!=null) {
            db.update("update trade_inquiry set status='pending' where id=?",source);
            db.event("inquiry",source,member,actor,"撤销成交",order.get("orderNo").toString());
        }
        db.event("order",id,member,actor,"撤销补录",source==null?note:"申请 #"+source+" · "+note);
    }
}
