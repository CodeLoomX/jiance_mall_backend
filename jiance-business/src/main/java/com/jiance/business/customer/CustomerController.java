package com.jiance.business.customer;

import static com.jiance.business.order.TradeData.*;
import static com.jiance.common.core.domain.AjaxResult.success;
import com.jiance.business.order.TradeData;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import com.jiance.common.utils.SecurityUtils;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/customer")
public class CustomerController {
    public record Change(String text) {}
    private final TradeData db;
    private final MemberSessions sessions;
    private static final String FIELDS="id,nickname,avatar_url,real_name,phone,gender,phone_source,status,remark,create_time,update_time,last_login_time,last_active_time";

    public CustomerController(TradeData db,MemberSessions sessions) {
        this.db=db;
        this.sessions=sessions;
    }

    private void decorate(Map<String,Object> row) {
        row.put("phone",mask(row.get("phone")));
        row.put("online","1".equals(row.get("status")) && sessions.online(number(row,"id")));
    }

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('business:customer:list')")
    @SuppressWarnings("unchecked")
    public AjaxResult list(@RequestParam Map<String,String> q,@RequestParam(defaultValue="1") int pageNum,
                           @RequestParam(defaultValue="10") int pageSize) {
        var filter=new Filter().where("del_flag='0'").search(q.get("keyword"),"id","nickname","real_name","phone")
            .equal("status",q.get("status"));
        if (!q.getOrDefault("from","").isBlank()) filter.where("create_time>=?",q.get("from"));
        if (!q.getOrDefault("to","").isBlank()) filter.where("create_time<date_add(?,interval 1 day)",q.get("to"));
        var page=db.page(FIELDS,"trade_member",filter,"id desc",pageNum,pageSize);
        ((List<Map<String,Object>>)page.get("rows")).forEach(this::decorate);
        return page;
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('business:customer:query')")
    public AjaxResult detail(@PathVariable long id) {
        var row=db.one("select "+FIELDS+",appid from trade_member where id=? and del_flag='0'",id);
        if (row==null) throw new ServiceException("用户不存在",404);
        decorate(row);
        row.put("orders",db.list("select order_no,item_name,order_status,pay_status,create_time from trade_order where member_id=? order by id desc limit 30",id));
        row.put("inquiries",db.list("select id,item_name,status,create_time from trade_inquiry where member_id=? order by id desc limit 30",id));
        return success(row);
    }

    @GetMapping("/{id}/events")
    @PreAuthorize("@ss.hasPermi('business:customer:log')")
    public AjaxResult events(@PathVariable long id) {
        return success(db.list("select subject,action,actor,detail,create_time from trade_event where member_id=? order by id desc limit 100",id));
    }

    @PostMapping("/{id}/phone")
    @PreAuthorize("@ss.hasPermi('business:customer:phone')")
    public AjaxResult phone(@PathVariable long id) {
        var row=db.one("select phone from trade_member where id=? and del_flag='0'",id);
        if (row==null) throw new ServiceException("用户不存在",404);
        db.event("member",id,id,SecurityUtils.getUsername(),"查看电话","");
        return success(row);
    }

    @PostMapping("/{id}/{action:remark|block|unblock|remove}")
    @PreAuthorize("@ss.hasPermi('business:customer:' + (#action == 'unblock' ? 'block' : #action))")
    @Transactional
    public AjaxResult change(@PathVariable long id,@PathVariable String action,@RequestBody Change body) {
        var member=db.one("select status from trade_member where id=? and del_flag='0' for update",id);
        if (member==null) throw new ServiceException("用户不存在",404);
        String text=clean(body.text(),500);
        String label;
        if ("remark".equals(action)) {
            db.update("update trade_member set remark=?,update_time=now() where id=?",text,id);
            label="修改备注";
            text=text.isEmpty()?"已清空":"已更新";
        } else {
            if (text.isBlank()) throw new ServiceException("请填写原因",400);
            boolean remove="remove".equals(action), unblock="unblock".equals(action);
            label=remove?"删除":unblock?"解黑":"拉黑";
            if (remove && db.count("""
                select count(*) from trade_order where member_id=? and order_status not in ('completed','refunded','closed')
                """,id)>0) throw new ServiceException("用户有未完成的订单，请先处理");
            if (remove && db.count("select count(*) from trade_inquiry where member_id=? and status!='closed'",id)>0)
                throw new ServiceException("用户有未结束的联系申请，请先处理");
            db.update("""
                update trade_member set status=?,session_version=session_version+1,del_flag=?,
                deleted_at=if(?,now(),null),update_time=now() where id=?
                """,unblock?"1":"0",remove?"2":"0",remove,id);
            sessions.revoke(id);
        }
        db.event("member",id,id,SecurityUtils.getUsername(),label,text);
        return success();
    }
}
