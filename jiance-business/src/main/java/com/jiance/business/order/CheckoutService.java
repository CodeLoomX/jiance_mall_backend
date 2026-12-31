package com.jiance.business.order;

import static com.jiance.business.order.TradeData.*;
import com.alibaba.fastjson2.JSON;
import com.jiance.business.course.mapper.BizCourseMapper;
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
        Integer profileVersion,String name,String phone,String requestKey,String buyerRemark,String preference,Integer policyVersion) {}
    record Offer(String name, int price, int version, String teachingMode, String snapshot, Map<String,Object> policy) {}

    private final TradeData db;
    private final MemberService members;
    private final ProductService products;
    private final BizCourseMapper courses;
    private final PaymentMode payment;

    public CheckoutService(TradeData db, MemberService members, ProductService products, BizCourseMapper courses, PaymentMode payment) {
        this.payment=payment;
        this.db=db;
        this.members=members;
        this.products=products;
        this.courses=courses;
    }

    private Offer load(Checkout request, boolean lock) {
        if (request.itemId()==null) throw new ServiceException("请选择购买项目",400);
        // 旧客户端的选班订单不能静默变成未排班订单。
        if (request.scheduleId()!=null || request.scheduleVersion()!=null)
            throw new ServiceException("购买流程已更新，请重新进入详情页",409);
        if ("course".equals(request.type())) {
            var course=courses.selectPublishedCourseById(request.itemId(),lock);
            if (course==null || !"1".equals(course.getStatus())) throw new ServiceException("课程已下架",404);
            if (!Boolean.TRUE.equals(course.getOnlinePayEnabled())) throw new ServiceException("课程已改为联系顾问",410);
            return new Offer(course.getName(),course.getPriceFen(),course.getSaleVersion(),course.getTeachingMode(),
                JSON.toJSONString(Map.of("category",course.getCategory(),"hours",course.getHoursDesc(),
                    "trainingDays",Objects.requireNonNullElse(course.getTrainingDays(),1))),CourseJourney.policy(db));
        }
        if ("product".equals(request.type())) {
            var product=products.detail(request.itemId(),false,lock);
            if (!enabled(product)) throw new ServiceException("商品已改为联系顾问",410);
            return new Offer((String)product.get("name"),(int)number(product,"priceFen"),(int)number(product,"saleVersion"),
                null,JSON.toJSONString(Map.of("specs",product.get("specs"),
                "unit",product.get("unit"),"deliveryDesc",product.get("deliveryDesc"))),null);
        }
        throw new ServiceException("请选择课程或商品",400);
    }

    private void validateOffer(Checkout req, Offer offer) {
        if (offer.price()<=0 || !Objects.equals(req.saleVersion(),offer.version()))
            throw new ServiceException("购买信息有变化，请重新确认",409);
    }

    public Offer preview(Checkout req) {
        payment.requireCheckout();
        var offer=load(req,false);
        validateOffer(req,offer);
        return offer;
    }

    @Transactional
    public Map<String,Object> create(Session user,Checkout req) {
        payment.requireCheckout();
        var profile=members.profile(user,true);
        String key=required(req.requestKey(),64,"请求编号");
        var existing=db.one("select order_no,biz_type,course_id,product_id from trade_order where member_id=? and request_key=?",user.id(),key);
        if (existing!=null) {
            if (!Objects.equals(req.type(),existing.get("bizType"))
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
        // 上方已锁定会员，避免多次点击或两个设备为同一门未结课课程重复付款。
        if (course) {
            var prior=db.one("""
                select order_no from trade_order where member_id=? and course_id=? and del_flag='0'
                and pay_status in ('paid','refunding','unrecorded') and order_status in ('pending_schedule','pending_confirm','scheduled')
                order by id desc limit 1 for update
                """,user.id(),req.itemId());
            if (prior!=null) return Map.of("orderNo",prior.get("orderNo"));
        }
        var offer=load(req,true);
        validateOffer(req,offer);
        if (course && req.policyVersion()!=null && !req.policyVersion().equals(offer.policy().get("version")))
            throw new ServiceException("报名说明已更新，请重新核对",409);
        String no="M"+UUID.randomUUID().toString().replace("-","");
        db.update("""
            insert into trade_order(order_no,member_id,request_key,biz_type,course_id,product_id,item_name,
            teaching_mode,snapshot,sale_version,student_name,student_phone,contact_version,confirmed_at,
            buyer_remark,amount_fen,paid_fen,pay_method,pay_status,order_status,seat_status,expire_time,pay_time)
            values(?,?,?,?,?,?,?,?,?,?,?,?,?,now(),?,?,?,'mock','paid',?,'none',date_add(now(),interval 15 minute),now())
            """,no,user.id(),key,req.type(),course?req.itemId():null,course?null:req.itemId(),offer.name(),
            offer.teachingMode(),offer.snapshot(),offer.version(),contact.name(),contact.phone(),req.profileVersion(),
            clean(req.buyerRemark(),300),offer.price(),offer.price(),course?"pending_schedule":"pending_delivery");
        long id=db.count("select id from trade_order where order_no=?",no);
        if (course) CourseJourney.book(db,id,offer.policy(),req.preference());
        db.event("order",id,user.id(),"本人","提交订单",offer.name());
        db.event("order",id,user.id(),"系统","模拟支付成功","");
        return Map.of("orderNo",no);
    }
}
