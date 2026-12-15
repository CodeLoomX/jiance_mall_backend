package com.jiance.business.order;

import static com.jiance.business.order.TradeData.*;
import com.alibaba.fastjson2.JSON;
import com.jiance.business.content.service.ContentCacheService;
import com.jiance.business.course.mapper.BizCourseMapper;
import com.jiance.business.course.mapper.BizCourseScheduleMapper;
import com.jiance.business.customer.Contact;
import com.jiance.business.customer.MemberService;
import com.jiance.business.customer.MemberSessions.Session;
import com.jiance.business.product.ProductService;
import com.jiance.common.exception.ServiceException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckoutService {
    public record Checkout(String type,Long itemId,Long scheduleId,Integer saleVersion,Integer scheduleVersion,
        Integer profileVersion,String name,String phone,String requestKey,String buyerRemark) {}
    record Offer(String name,int price,int version,String scheduleName,Object date,Object time,String location,
                 String teachingMode,String snapshot,Integer scheduleVersion) {}

    private final TradeData db;
    private final MemberService members;
    private final ProductService products;
    private final BizCourseMapper courses;
    private final BizCourseScheduleMapper schedules;
    private final ContentCacheService cache;

    public CheckoutService(TradeData db, MemberService members, ProductService products, BizCourseMapper courses,
                           BizCourseScheduleMapper schedules, ContentCacheService cache) {
        this.db=db;
        this.members=members;
        this.products=products;
        this.courses=courses;
        this.schedules=schedules;
        this.cache=cache;
    }

    private Offer load(Checkout request, boolean lock) {
        if (request.itemId()==null) throw new ServiceException("请选择购买项目",400);
        if ("course".equals(request.type()) && request.scheduleId()!=null) {
            var course=lock?courses.lockCourse(request.itemId()):courses.selectCourseById(request.itemId());
            if (course==null || !"1".equals(course.getStatus())) throw new ServiceException("课程已下架",404);
            if (!Boolean.TRUE.equals(course.getOnlinePayEnabled())) throw new ServiceException("课程已改为联系顾问",410);
            var plan=lock?schedules.lockSchedule(request.scheduleId()):schedules.selectScheduleById(request.scheduleId());
            if (plan==null || !request.itemId().equals(plan.getCourseId())) throw new ServiceException("请重新选择班期",409);
            if ("课程已下架".equals(plan.getUnavailableReason())) throw new ServiceException("课程已下架",404);
            if (plan.getUnavailableReason()!=null) throw new ServiceException(plan.getUnavailableReason(),409);
            return new Offer(course.getName(),course.getPriceFen(),course.getSaleVersion(),plan.getScheduleName(),
                plan.getStartDate(),plan.getStartTime(),plan.getLocation(),course.getTeachingMode(),
                JSON.toJSONString(Map.of("category",course.getCategory(),"hours",course.getHoursDesc())),plan.getSaleVersion());
        }
        if ("product".equals(request.type()) && request.scheduleId()==null) {
            var product=products.detail(request.itemId(),false,lock);
            if (!enabled(product)) throw new ServiceException("商品已改为联系顾问",410);
            return new Offer((String)product.get("name"),(int)number(product,"priceFen"),(int)number(product,"saleVersion"),
                null,null,null,null,null,JSON.toJSONString(Map.of("specs",product.get("specs"),
                "unit",product.get("unit"),"deliveryDesc",product.get("deliveryDesc"))),null);
        }
        throw new ServiceException("请选择课程班期或商品",400);
    }

    private void validateOffer(Checkout req, Offer offer) {
        if (offer.price()<=0 || !Objects.equals(req.saleVersion(),offer.version())
            || !Objects.equals(req.scheduleVersion(),offer.scheduleVersion()))
            throw new ServiceException("购买信息有变化，请重新确认",409);
    }

    public Offer preview(Checkout req) {
        var offer=load(req,false);
        validateOffer(req,offer);
        return offer;
    }

    @Transactional
    public Map<String,Object> create(Session user,Checkout req) {
        var profile=members.profile(user,true);
        String key=required(req.requestKey(),64,"请求编号");
        var existing=db.one("select order_no,biz_type,course_id,schedule_id,product_id from trade_order where member_id=? and request_key=?",user.id(),key);
        if (existing!=null) {
            if (!Objects.equals(req.type(),existing.get("bizType")) || !Objects.equals(req.scheduleId(),existing.get("scheduleId"))
                || !Objects.equals(req.itemId(),existing.get("courseId")!=null?existing.get("courseId"):existing.get("productId")))
                throw new ServiceException("请重新确认购买项目",409);
            return Map.of("orderNo",existing.get("orderNo"));
        }
        var contact=new Contact(req.name(),req.phone());
        contact.requireBoth();
        if (req.profileVersion()==null || req.profileVersion()!=number(profile,"profileVersion")
            || !contact.name().equals(profile.get("realName")) || !contact.phone().equals(profile.get("phone")))
            throw new ServiceException("联系信息已变化，请重新确认",422);
        boolean course="course".equals(req.type());
        if (course && req.scheduleId()!=null) {
            var prior=db.one("select order_no,course_id from trade_order where member_id=? and active_schedule=?",user.id(),req.scheduleId());
            if (prior!=null && Objects.equals(prior.get("courseId"),req.itemId())) return Map.of("orderNo",prior.get("orderNo"));
        }
        var offer=load(req,true);
        validateOffer(req,offer);
        String no="M"+UUID.randomUUID().toString().replace("-","");
        if (course) {
            if (db.one("""
                select id from trade_order where schedule_id=? and seat_status in ('held','confirmed')
                and student_name=? and student_phone=? and del_flag='0' limit 1 for update
                """,req.scheduleId(),contact.name(),contact.phone())!=null)
                throw new ServiceException("该学员已在本班期报名，请联系教务核对",409);
            int occupied=db.update("""
                update biz_course_schedule set mock_count=mock_count+1,version=version+1
                where id=? and course_id=? and sale_version=? and del_flag='0' and enrollment_open=1
                  and enrolled_count+mock_count<capacity and deadline>timestampadd(hour,8,utc_timestamp())
                  and timestamp(start_date,start_time)>timestampadd(hour,8,utc_timestamp())
                """,req.scheduleId(),req.itemId(),offer.scheduleVersion());
            if (occupied!=1) throw new ServiceException("该班期已不可报名，请重新选择",409);
            cache.evictHomeInit();
        }
        db.update("""
            insert into trade_order(order_no,member_id,request_key,biz_type,course_id,schedule_id,product_id,item_name,
            schedule_name,start_date,start_time,location,teaching_mode,snapshot,sale_version,student_name,student_phone,
            contact_version,confirmed_at,buyer_remark,amount_fen,paid_fen,pay_method,pay_status,order_status,seat_status,expire_time,pay_time)
            values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,now(),?,?,?,'mock','paid',?,?,date_add(now(),interval 15 minute),now())
            """,no,user.id(),key,req.type(),course?req.itemId():null,req.scheduleId(),course?null:req.itemId(),offer.name(),
            offer.scheduleName(),offer.date(),offer.time(),offer.location(),offer.teachingMode(),offer.snapshot(),offer.version(),
            contact.name(),contact.phone(),req.profileVersion(),clean(req.buyerRemark(),300),offer.price(),offer.price(),
            course?"pending_confirm":"pending_delivery",course?"confirmed":"none");
        long id=db.count("select id from trade_order where order_no=?",no);
        db.event("order",id,user.id(),"本人","提交订单",offer.name());
        db.event("order",id,user.id(),"系统","模拟支付成功","");
        return Map.of("orderNo",no);
    }
}
