package com.jiance.business.inquiry;

import static com.jiance.business.order.TradeData.*;
import static com.jiance.common.core.domain.AjaxResult.success;
import com.jiance.business.customer.Contact;
import com.jiance.business.customer.MemberSessions;
import com.jiance.business.order.TradeData;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/miniapp")
public class InquiryController {
    public record Inquiry(String kind,Long itemId,String name,String phone,String detail,LocalDate visitDate,String requestKey) {}
    private final TradeData db;
    private final MemberSessions sessions;

    public InquiryController(TradeData db,MemberSessions sessions) {
        this.db=db;
        this.sessions=sessions;
    }

    @PostMapping("/inquiry")
    @Transactional
    public AjaxResult submit(@RequestBody Inquiry body,HttpServletRequest req) {
        sessions.limit("inquiry",req.getRemoteAddr(),12);
        var user=sessions.current(req);
        if (req.getHeader(MemberSessions.HEADER)!=null && user==null) throw new ServiceException("请重新登录",401);
        Long member=user==null?null:user.id();
        if (member!=null && db.one("select id from trade_member where id=? and status='1' and del_flag='0' and session_version=? for update",member,user.version())==null)
            throw new ServiceException("请重新登录",401);
        String key=required(body.requestKey(),64,"请求编号");
        var contact=new Contact(body.name(),body.phone());
        contact.requireBoth();
        String name;
        if ("visit".equals(body.kind())) {
            if (body.visitDate()==null || body.visitDate().isBefore(LocalDate.now(ZoneId.of("Asia/Shanghai"))))
                throw new ServiceException("请选择有效的预约日期",400);
            name="预约到访";
        } else {
            String sql=switch (body.kind()==null?"":body.kind()) {
                case "product" -> "select name from biz_product where id=? and status='1' and del_flag='0'";
                case "course" -> """
                    select c.name from biz_course c join biz_course_category k on c.category=k.code
                    where c.id=? and c.status='1' and c.del_flag='0' and k.status='1' and k.del_flag='0'
                    """;
                default -> throw new ServiceException("请选择咨询项目",400);
            };
            var row=db.one(sql+" for update",body.itemId());
            if (row==null) throw new ServiceException("该项目已下架",404);
            name=(String)row.get("name");
        }
        db.update("""
            insert into trade_inquiry(member_id,request_key,kind,item_id,item_name,name,phone,detail,visit_date)
            values(?,?,?,?,?,?,?,?,?) on duplicate key update id=id
            """,member,key,body.kind(),body.itemId(),name,contact.name(),contact.phone(),clean(body.detail(),500),body.visitDate());
        return success();
    }

    @GetMapping("/member/inquiries")
    public AjaxResult mine(@RequestAttribute MemberSessions.Session mp) {
        return success(db.list("""
            select id,kind,item_id,item_name,name,phone,detail,visit_date,status,create_time from trade_inquiry
            where member_id=? order by id desc
            """,mp.id()));
    }

    @PostMapping("/member/inquiries/{id}/cancel")
    @Transactional
    public AjaxResult cancel(@RequestAttribute MemberSessions.Session mp,@PathVariable long id) {
        if (db.update("update trade_inquiry set status='closed' where member_id=? and id=? and status='pending'",mp.id(),id)!=1)
            throw new ServiceException("申请已处理，请刷新记录");
        db.event("inquiry",id,mp.id(),"本人","取消申请","");
        return success();
    }
}
