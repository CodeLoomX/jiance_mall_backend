package com.jiance.business.customer;

import static com.jiance.business.order.TradeData.clean;
import com.jiance.common.annotation.Log;
import com.jiance.common.enums.BusinessType;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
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
    private final CustomerRecords records;

    public CustomerController(TradeData db, MemberSessions sessions, CustomerRecords records) {
        this.db=db;
        this.sessions=sessions;
        this.records=records;
    }

    @GetMapping("/list")
    @PreAuthorize("@ss.hasPermi('business:customer:list')")
    public AjaxResult list(@RequestParam Map<String,String> q,@RequestParam(defaultValue="1") int pageNum,
                           @RequestParam(defaultValue="10") int pageSize) {
        return records.page(q,pageNum,pageSize);
    }

    @PostMapping("/export")
    @PreAuthorize("@ss.hasPermi('business:customer:list') and @ss.hasPermi('business:customer:export')")
    @Log(title="导出客户档案",businessType=BusinessType.EXPORT,isSaveRequestData=false)
    public void export(@RequestParam Map<String,String> q,HttpServletResponse response) throws IOException {
        records.export(q,response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('business:customer:query')")
    public AjaxResult detail(@PathVariable long id) {
        return success(records.detail(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@ss.hasPermi('business:customer:edit') and (#change.remark() == null or @ss.hasPermi('business:customer:remark'))")
    public AjaxResult edit(@PathVariable long id,@RequestBody CustomerRecords.Edit change) {
        records.edit(id,change,SecurityUtils.getUsername());
        return success();
    }

    @GetMapping("/{id}/{kind:orders|inquiries|events}")
    @PreAuthorize("@ss.hasPermi('business:customer:query') and (#kind != 'events' or @ss.hasPermi('business:customer:log'))")
    public AjaxResult records(@PathVariable long id,@PathVariable String kind,
                              @RequestParam(defaultValue="1") int pageNum,@RequestParam(defaultValue="10") int pageSize) {
        return records.history(id,kind,pageNum,pageSize);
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
            db.update("update trade_member set remark=?,profile_version=profile_version+1,update_time=now() where id=?",text,id);
            label="修改备注";
            text=text.isEmpty()?"已清空":"已更新";
        } else {
            if (text.isBlank()) throw new ServiceException("请填写原因",400);
            boolean remove="remove".equals(action), unblock="unblock".equals(action);
            label=remove?"删除":unblock?"解黑":"拉黑";
            if (remove && db.count("""
                select count(*) from trade_order where member_id=? and order_status not in ('completed','refunded','closed','voided')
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
