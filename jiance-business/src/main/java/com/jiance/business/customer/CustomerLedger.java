package com.jiance.business.customer;

import com.alibaba.fastjson2.JSON;
import com.jiance.business.order.TradeData;
import com.jiance.business.order.TradeScope;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import java.util.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import static com.jiance.business.order.TradeData.*;

@Service
public class CustomerLedger {
    public record NewCustomer(String realName, String phone, String company, List<String> tags, String remark) {}
    public record Link(long memberId, Integer profileVersion, String reason) {}
    public record Merge(long memberId, Integer profileVersion, Integer sourceVersion, String reason) {}

    private final TradeData db;

    public CustomerLedger(TradeData db) {
        this.db = db;
    }

    static ServiceException duplicate() {
        return new ServiceException("相同姓名和手机号已有客户档案，请搜索后选择",409);
    }

    static void checkContact(TradeData db, Contact contact, long exclude) {
        contact.requireBoth();
        if (db.one("""
                select id from trade_member where phone=? and real_name=? and del_flag='0' and id<>? limit 1 for update
                """,contact.phone(),contact.name(),exclude)!=null) throw duplicate();
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public Map<String,Object> create(NewCustomer body, String actor) {
        Contact contact = new Contact(body.realName(),body.phone());
        checkContact(db,contact,0);
        var tags = CustomerRecords.tags(body.tags()==null ? List.of() : body.tags());
        String company=clean(body.company(),120);
        try {
            db.update("""
                insert into trade_member(customer_source,real_name,phone,phone_source,company,customer_tags,remark)
                values('offline',?,?,'offline',?,?,?)
                """,contact.name(),contact.phone(),company,JSON.toJSONString(tags),clean(body.remark(),500));
        } catch (DuplicateKeyException ex) {
            throw duplicate();
        }
        long id = db.count("select last_insert_id()");
        db.event("member",id,id,actor,"建立线下档案","");
        return Map.of("id",id,"realName",contact.name(),"phone",mask(contact.phone()),"profileVersion",0,
            "company",company,"tags",tags,"customerSource","offline");
    }

    private Map<String,Object> lock(long id, Integer version) {
        var row = db.one("""
            select id,real_name,phone,customer_source,company,customer_tags,remark,profile_version
            from trade_member where id=? and status='1' and del_flag='0' for update
            """,id);
        if (row==null) throw new ServiceException("客户不存在或已停用",409);
        if (version==null || number(row,"profileVersion")!=version)
            throw new ServiceException("客户资料已更新，请重新核实",409);
        return row;
    }

    private static void match(Map<String,Object> record, Map<String,Object> member) {
        if (record==null) throw new ServiceException("记录不存在",404);
        if (record.get("memberId")!=null) throw new ServiceException("记录已关联客户，请刷新",409);
        if (!Objects.equals(member.get("realName"),record.get("name")) || !Objects.equals(member.get("phone"),record.get("phone")))
            throw new ServiceException("姓名或联系电话与客户档案不一致，请核对后关联",409);
    }

    private void attach(String kind, Map<String,Object> row, long member, String actor, String reason) {
        long id = number(row,"id");
        String table = "order".equals(kind) ? "trade_order" : "trade_inquiry";
        try {
            if (db.update("update "+table+" set member_id=? where id=? and member_id is null",member,id)!=1)
                throw new ServiceException("记录已关联，请刷新",409);
        } catch (DuplicateKeyException ex) {
            throw new ServiceException("客户已有同班报名或重复单据，请核对订单",409);
        }
        db.update("update trade_event set member_id=? where subject=? and target_id=? and member_id is null",member,kind,id);
        db.event(kind,id,member,actor,"关联客户","客户 #"+member+" · "+reason);
    }

    /** 直接复用访客留下的联系方式。建档与关联任何一步冲突均整体回滚。 */
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public long createAndLink(String kind, long id, String reason, String actor) {
        String proof=required(reason,200,"核实依据");
        var row=db.one("order".equals(kind)
            ? "select student_name name,student_phone phone,biz_type type,member_id from trade_order where id=? and pay_method='offline' and del_flag='0'"
            : "select name,phone,kind type,member_id from trade_inquiry where id=?",id);
        if (row==null) throw new ServiceException("记录不存在",404);
        TradeScope.current().require(row.get("type"));
        if (row.get("memberId")!=null) throw new ServiceException("记录已关联客户，请刷新",409);
        var customer=create(new NewCustomer((String)row.get("name"),(String)row.get("phone"),null,List.of(),null),actor);
        long member=number(customer,"id");
        link(kind,id,new Link(member,0,proof),actor);
        return member;
    }

    /** 仅列出同名同号的访客单据。已成交的申请随订单一起处理。 */
    @Transactional(readOnly=true)
    public AjaxResult candidates(long id, String keyword, int page, int size) {
        var member=db.one("select real_name,phone from trade_member where id=? and del_flag='0' and status='1'",id);
        if (member==null) throw new ServiceException("客户不存在或已停用",409);
        if (Objects.toString(member.get("phone"),"").isBlank() || Objects.toString(member.get("realName"),"").isBlank())
            throw new ServiceException("请先补齐客户姓名和手机号",400);
        var scope=TradeScope.current();
        String from="""
            (select o.id,o.order_no,o.item_name,o.biz_type,null kind,o.student_name name,o.student_phone phone,
              o.schedule_name,if(o.amount_fen=0,null,o.paid_fen) paid_fen,o.pay_status,o.order_status,null status,
              o.source_inquiry_id,coalesce(o.pay_time,o.create_time) create_time
            from trade_order o where o.member_id is null and o.del_flag='0' and o.pay_method='offline' and %s
            union all
            select i.id,null,i.item_name,null,i.kind,i.name,i.phone,null,null,null,null,i.status,null,i.create_time
            from trade_inquiry i where i.member_id is null and %s
              and not exists(select 1 from trade_order t where t.source_inquiry_id=i.id)) candidates
            """.formatted(scope.orders("o."),scope.inquiries("i."));
        var filter=new Filter().where("name=? and phone=?",member.get("realName"),member.get("phone"))
            .search(keyword,"item_name","order_no","schedule_name");
        return db.page("""
            id,order_no,item_name,biz_type,kind,schedule_name,paid_fen,pay_status,order_status,status,source_inquiry_id,create_time
            """,from,filter,"create_time desc,id desc,order_no desc",page,size);
    }

    /** 锁顺序与转单、撤销保持一致。已转单时必须同时关联原申请和成交记录。 */
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void link(String kind, long id, Link link, String actor) {
        var member=lock(link.memberId(),link.profileVersion());
        String reason=required(link.reason(),200,"核实依据");
        var scope=TradeScope.current();
        boolean fromOrder="order".equals(kind);
        Long inquiryId=id;
        if (fromOrder) {
            var info=db.one("select source_inquiry_id,biz_type from trade_order where id=? and del_flag='0'",id);
            if (info==null) throw new ServiceException("订单不存在",404);
            scope.require(info.get("bizType"));
            inquiryId=(Long)info.get("sourceInquiryId");
        }
        Map<String,Object> inquiry=null;
        if (inquiryId!=null) {
            inquiry=db.one("select id,member_id,kind,name,phone from trade_inquiry where id=? for update",inquiryId);
            if (inquiry==null) throw new ServiceException("申请不存在",404);
            scope.require(inquiry.get("kind"));
            match(inquiry,member);
        }
        var order=db.one("""
            select id,member_id,biz_type,source_inquiry_id,student_name name,student_phone phone,pay_method
            from trade_order where del_flag='0' and
            """+(fromOrder?"id=?":"source_inquiry_id=?")+" for update",id);
        if (fromOrder && order==null) throw new ServiceException("订单不存在",404);
        if (order!=null) {
            scope.require(order.get("bizType"));
            if (!"offline".equals(order.get("payMethod")) || !Objects.equals(inquiryId,order.get("sourceInquiryId")))
                throw new ServiceException("订单来源已变化，请刷新后核实",409);
            match(order,member);
            attach("order",order,link.memberId(),actor,reason);
        }
        if (inquiry!=null) attach("inquiry",inquiry,link.memberId(),actor,reason);
    }

    /** 两份档案由专人核对后归并。微信个人资料优先，线下原档保留归属指针。 */
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void merge(long id, Merge body, String actor) {
        long target=body.memberId();
        if (target==id) throw new ServiceException("请选择对应的微信用户",400);
        String reason=required(body.reason(),200,"核实依据");
        var first=lock(Math.min(id,target),id<target?body.sourceVersion():body.profileVersion());
        var second=lock(Math.max(id,target),id<target?body.profileVersion():body.sourceVersion());
        var source=id<target?first:second;
        var dest=id<target?second:first;
        if (!"offline".equals(source.get("customerSource")) || !"wechat".equals(dest.get("customerSource"))
            || !Objects.equals(source.get("phone"),dest.get("phone")) || !Objects.equals(source.get("realName"),dest.get("realName")))
            throw new ServiceException("请核对线下客户和微信用户的姓名、手机号",409);
        var tags=new LinkedHashSet<String>();
        for (var row:List.of(dest,source)) {
            if (row.get("customerTags")!=null) tags.addAll(JSON.parseArray(row.get("customerTags").toString(),String.class));
        }
        if (tags.size()>8) throw new ServiceException("合并后标签超过 8 个，请先整理标签",409);
        String remark=Objects.toString(dest.get("remark"),"");
        String offline=Objects.toString(source.get("remark"),"");
        if (!offline.isBlank() && !offline.equals(remark)) remark=remark.isBlank()?offline:remark+"\n"+offline;
        if (remark.length()>500) throw new ServiceException("合并后备注过长，请先整理备注",409);
        String company=Objects.toString(dest.get("company"),"");
        if (company.isBlank()) company=Objects.toString(source.get("company"),"");
        db.update("update trade_inquiry set member_id=? where member_id=?",target,id);
        try {
            db.update("update trade_order set member_id=? where member_id=?",target,id);
        } catch (DuplicateKeyException ex) {
            throw new ServiceException("两个档案有重复班期或单据，请先核对订单",409);
        }
        db.update("update trade_event set member_id=? where member_id=?",target,id);
        db.update("""
            update trade_member set company=?,customer_tags=?,remark=?,profile_version=profile_version+1,update_time=now()
            where id=?
            """,company,JSON.toJSONString(tags),remark,target);
        db.update("""
            update trade_member set merged_into=?,status='0',del_flag='2',deleted_at=now(),update_time=now(),
            profile_version=profile_version+1 where id=?
            """,target,id);
        db.event("member",target,target,actor,"合并线下档案","原客户 #"+id+" → #"+target+" · "+reason);
    }
}
