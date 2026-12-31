package com.jiance.business.customer;

import com.alibaba.fastjson2.JSON;
import com.jiance.business.report.BusinessSheet;
import com.jiance.business.order.TradeData;
import com.jiance.business.order.TradeScope;
import com.jiance.common.utils.SecurityUtils;
import com.jiance.business.order.TradeData.Filter;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.jiance.business.order.TradeData.*;

@Service
public class CustomerRecords {
    public record Edit(String company, List<String> tags, String remark, Integer profileVersion, String realName, String phone) {}

    private static final String FIELDS = """
        m.id,m.customer_source,m.nickname,m.avatar_url,m.real_name,m.phone,m.gender,m.phone_source,m.status,m.remark,
        m.company,m.customer_tags,m.profile_version,m.create_time,m.update_time,m.last_login_time,m.last_active_time
        """;
    private static final Map<String,String> ORDER_GROUPS = Map.of(
        "pendingConfirm", "pay_status in ('paid','unrecorded') and order_status='pending_schedule'",
        "processing", "pay_status in ('paid','unrecorded') and order_status in ('pending_confirm','scheduled','pending_delivery')",
        "completed", "pay_status in ('paid','unrecorded') and order_status='completed'",
        "refunds", "pay_status in ('refunding','refunded')",
        "ended", "pay_status='voided'"
    );
    // 先按会员统计两类单据，避免订单和咨询交叉连接导致金额重复。
    private static final String ORDER_TOTALS = """
        count(*) order_count,
        coalesce(sum(case when pay_status in ('paid','refunding') and pay_method<>'mock' then paid_fen else 0 end),0) total_spent_fen,
        coalesce(sum(case when pay_status in ('paid','refunding') and pay_method='mock' then paid_fen else 0 end),0) mock_spent_fen,
        count(case when biz_type='course' and pay_status in ('paid','refunding','unrecorded') and pay_method<>'mock' then 1 end) registration_count,
        count(case when biz_type='course' and pay_status in ('paid','refunding') and pay_method='mock' then 1 end) mock_registration_count,
        count(case when %s then 1 end) pending_confirm,
        count(case when %s then 1 end) processing,
        count(case when %s then 1 end) completed,
        count(case when %s then 1 end) refunds,
        count(case when %s then 1 end) ended
        """.formatted(ORDER_GROUPS.get("pendingConfirm"), ORDER_GROUPS.get("processing"),
            ORDER_GROUPS.get("completed"), ORDER_GROUPS.get("refunds"), ORDER_GROUPS.get("ended"));
    private static final String REQUEST_TOTALS = """
        count(case when kind in ('product','course') then 1 end) inquiry_count,
        count(case when kind='visit' then 1 end) visit_count
        """;
    private static final String STATS = """
        coalesce(o.total_spent_fen,0) total_spent_fen,coalesce(o.mock_spent_fen,0) mock_spent_fen,
        coalesce(o.registration_count,0) registration_count,coalesce(o.mock_registration_count,0) mock_registration_count,
        coalesce(i.inquiry_count,0) inquiry_count,coalesce(i.visit_count,0) visit_count
        """;
    private static String exportFrom(TradeScope scope) {
        return "trade_member m left join (select member_id," + ORDER_TOTALS +
            " from trade_order where del_flag='0' and "+scope.orders("")+" group by member_id) o on o.member_id=m.id " +
            "left join (select member_id," + REQUEST_TOTALS + " from trade_inquiry where "+scope.inquiries("")+
            " group by member_id) i on i.member_id=m.id";
    }

    private final TradeData db;
    private final MemberSessions sessions;

    public CustomerRecords(TradeData db, MemberSessions sessions) {
        this.db = db;
        this.sessions = sessions;
    }

    public Map<String,Object> summary(long id) {
        return summary(id,new TradeScope(true,true,true));
    }

    private Map<String,Object> summary(long id, TradeScope scope) {
        return db.one("select m.company,o.*,i.* from trade_member m cross join (select " + ORDER_TOTALS +
            " from trade_order where member_id=? and del_flag='0' and "+scope.orders("")+") o cross join (select " + REQUEST_TOTALS +
            " from trade_inquiry where member_id=? and "+scope.inquiries("")+") i where m.id=? and m.del_flag='0'", id, id, id);
    }

    @Transactional(readOnly=true)
    public AjaxResult mine(long id, String kind, String group, int page, int size) {
        var filter = new Filter().where("member_id=?",id);
        if ("orders".equals(kind)) {
            filter.where("t.del_flag='0'");
            if (!"all".equals(group)) {
                String clause = ORDER_GROUPS.get(group);
                if (clause == null) throw new ServiceException("请选择订单状态",400);
                filter.where(clause);
            }
            var result = db.page("""
                t.order_no,t.item_name,coalesce(p.schedule_name,t.schedule_name) schedule_name,
                coalesce(p.start_date,t.start_date) start_date,coalesce(p.start_time,t.start_time) start_time,
                coalesce(p.location,t.location) location,j.reply,
                if(timestamp(p.start_date,p.start_time)>timestampadd(hour,8,utc_timestamp()),1,0) future,
                t.paid_fen,t.pay_method,t.pay_status,t.order_status,t.pay_time,t.create_time
                ""","trade_order t left join biz_course_schedule p on p.id=t.schedule_id and t.order_status<>'completed' left join trade_course_journey j on j.order_id=t.id",filter,"coalesce(t.pay_time,t.create_time) desc,t.id desc",page,size);
            return result.put("counts",db.one("select " + ORDER_TOTALS +
                " from trade_order where member_id=? and del_flag='0'", id));
        }
        if ("inquiries".equals(kind)) filter.where("kind in ('course','product')");
        else if ("visits".equals(kind)) filter.where("kind='visit'");
        else throw new ServiceException("请选择记录类型",400);
        return db.page("id,kind,item_id,item_name,name,phone,detail,visit_date,reception_time,reception_address,reception_note,visit_version,status,create_time",
            "trade_inquiry",filter,"id desc",page,size);
    }

    static List<String> tags(List<String> input) {
        if (input == null) throw new ServiceException("请重新加载用户标签",400);
        Set<String> result = new LinkedHashSet<>();
        for (String raw : input) {
            String tag = required(raw, 20, "标签名称");
            if (tag.chars().anyMatch(Character::isISOControl)) throw new ServiceException("标签包含无效字符",400);
            result.add(tag);
            if (result.size() > 8) throw new ServiceException("每位客户最多设置 8 个标签",400);
        }
        return List.copyOf(result);
    }

    private List<String> readTags(Object raw) {
        return raw == null ? List.of() : JSON.parseArray(raw.toString(), String.class);
    }

    private void decorate(Map<String,Object> row) {
        row.put("phone", mask(row.get("phone")));
        row.put("tags", readTags(row.remove("customerTags")));
        if (!SecurityUtils.hasPermi("business:customer:remark")) row.remove("remark");
        row.put("online", "wechat".equals(row.get("customerSource")) && "1".equals(row.get("status")) && sessions.online(number(row,"id")));
    }

    private String identityFields() {
        return SecurityUtils.hasPermi("business:customer:openid") ? ",m.openid" : "";
    }

    private Filter filter(Map<String,String> q) {
        var filter = new Filter().where("m.del_flag='0'").search(q.get("keyword"),
            "m.id","m.nickname","m.real_name","m.phone","m.company").equal("m.status",q.get("status")).equal("m.customer_source",q.get("source"));
        if (SecurityUtils.hasPermi("business:customer:openid") && !q.getOrDefault("openid","").isBlank())
            filter.equal("m.openid",clean(q.get("openid"),128));
        if (!q.getOrDefault("tag","").isBlank())
            filter.where("json_contains(m.customer_tags,json_quote(?))",clean(q.get("tag"),20));
        if (!q.getOrDefault("from","").isBlank()) filter.where("m.create_time>=?",q.get("from"));
        if (!q.getOrDefault("to","").isBlank()) filter.where("m.create_time<date_add(?,interval 1 day)",q.get("to"));
        return filter;
    }

    @SuppressWarnings("unchecked")
    @Transactional(readOnly=true)
    public AjaxResult page(Map<String,String> q, int page, int size) {
        var scope = TradeScope.current();
        var result = db.page(FIELDS + identityFields(), "trade_member m", filter(q), "m.id desc", page, size);
        var rows = (List<Map<String,Object>>) result.get("rows");
        if (!rows.isEmpty()) {
            // 先分页，再汇总这一页的会员，避免查找客户时重复扫描全量交易记录。
            var ids = new LinkedHashMap<Long,Map<String,Object>>();
            rows.forEach(r -> ids.put(number(r,"id"),r));
            TrafficService.attachStats(db,ids);
            String selected = " in (" + String.join(",", Collections.nCopies(ids.size(),"?")) + ")";
            var orders = db.list("select member_id," + ORDER_TOTALS + " from trade_order where del_flag='0' and "+scope.orders("")+" and member_id" +
                selected + " group by member_id", ids.keySet().toArray());
            var inquiries = db.list("select member_id," + REQUEST_TOTALS + " from trade_inquiry where "+scope.inquiries("")+" and member_id" +
                selected + " group by member_id", ids.keySet().toArray());
            for (var data: List.of(orders,inquiries)) {
                for (var stats: data) {
                    var row = ids.get(number(stats,"memberId"));
                    stats.remove("memberId");
                    row.putAll(stats);
                }
            }
            for (var row: rows) {
                decorate(row);
                for (String key: List.of("totalSpentFen","mockSpentFen","registrationCount","mockRegistrationCount",
                    "inquiryCount","visitCount","orderCount")) row.putIfAbsent(key,0);
            }
        }
        result.put("tags",db.list("""
            select distinct t.tag from trade_member m
            join json_table(m.customer_tags,'$[*]' columns(tag varchar(20) path '$')) t
            where m.del_flag='0' order by t.tag
            """).stream().map(t -> t.get("tag")).toList());
        return result;
    }

    public void export(Map<String,String> q, jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        try (var sheet = new BusinessSheet("客户档案","客户 ID","来源","昵称","姓名","联系电话","公司或单位","客户标签","账号状态",
            "累计消费（元）","报名次数","咨询次数","到访预约","模拟消费（元）","模拟报名","建档时间","最近登录")) {
            db.scan(FIELDS + "," + STATS, exportFrom(TradeScope.current()), filter(q),"m.id desc", r -> sheet.append(r.get("id").toString(),
                "offline".equals(r.get("customerSource"))?"线下建档":"微信用户", r.get("nickname"), r.get("realName"), mask(r.get("phone")), r.get("company"),
                String.join("、",readTags(r.get("customerTags"))),"1".equals(r.get("status"))?"正常":"已拉黑",
                BusinessSheet.yuan(r.get("totalSpentFen")),r.get("registrationCount"),r.get("inquiryCount"),r.get("visitCount"),
                BusinessSheet.yuan(r.get("mockSpentFen")),r.get("mockRegistrationCount"),r.get("createTime"),r.get("lastLoginTime")));
            sheet.write(response);
        }
    }

    @Transactional(readOnly=true)
    public Map<String,Object> detail(long id) {
        var row = db.one("select " + FIELDS + identityFields() + ",m.appid from trade_member m where id=? and del_flag='0'",id);
        if (row == null) throw new ServiceException("用户不存在",404);
        decorate(row);
        TrafficService.attachStats(db,Map.of(id,row));
        row.putAll(summary(id,TradeScope.current()));
        return row;
    }

    @Transactional
    public void edit(long id, Edit change, String actor) {
        var row = db.one("select company,customer_tags,remark,profile_version,customer_source,real_name,phone from trade_member where id=? and del_flag='0' for update", id);
        if (row == null) throw new ServiceException("用户不存在",404);
        if (change.profileVersion() == null || change.profileVersion() != number(row,"profileVersion"))
            throw new ServiceException("用户资料已更新，请刷新后重新编辑",409);
        var tags = tags(change.tags());
        String company = change.company()==null ? (String)row.get("company") : clean(change.company(),120);
        boolean orgChanged = !company.equals(row.get("company"));
        boolean tagsChanged = !tags.equals(readTags(row.get("customerTags")));
        String remark = change.remark()==null ? (String)row.get("remark") : clean(change.remark(),500);
        List<String> changed = new ArrayList<>();
        if (orgChanged) changed.add("公司或单位");
        if (tagsChanged) changed.add("客户标签");
        if (!Objects.equals(remark, row.get("remark"))) changed.add("内部备注");
        String name=(String)row.get("realName"), phone=(String)row.get("phone");
        if (change.realName()!=null || change.phone()!=null) {
            if (!"offline".equals(row.get("customerSource"))) throw new ServiceException("微信用户请由本人修改联系方式",400);
            var contact = new Contact(change.realName()==null?name:change.realName(), change.phone()==null?phone:change.phone());
            if (!Objects.equals(contact.name(),name) || !Objects.equals(contact.phone(),phone)) {
                CustomerLedger.checkContact(db,contact,id);
                if (!Objects.equals(contact.name(),name)) changed.add("姓名");
                if (!Objects.equals(contact.phone(),phone)) changed.add("联系电话");
                name=contact.name();
                phone=contact.phone();
            }
        }
        if (changed.isEmpty()) return;
        try {
            db.update("""
                update trade_member set company=?,customer_tags=?,remark=?,real_name=?,phone=?,profile_version=profile_version+1,
                  update_time=now() where id=?
                """,company,JSON.toJSONString(tags),remark,name,phone,id);
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw CustomerLedger.duplicate();
        }
        db.event("member",id,id,actor,"编辑客户档案",String.join("、",changed));
    }

    @SuppressWarnings("unchecked")
    @Transactional(readOnly=true)
    public AjaxResult history(long id, String kind, int page, int size) {
        if (db.count("select count(*) from trade_member where id=? and del_flag='0'",id)==0)
            throw new ServiceException("用户不存在",404);
        var f = new Filter().where("member_id=?",id);
        var scope = TradeScope.current();
        return switch (kind) {
            case "orders" -> db.page("""
                t.id,t.order_no,t.item_name,t.biz_type,coalesce(p.schedule_name,t.schedule_name) schedule_name,
                t.paid_fen,t.pay_method,t.order_status,t.pay_status,t.pay_time,t.create_time
                ""","trade_order t left join biz_course_schedule p on p.id=t.schedule_id and t.order_status<>'completed'",
                f.where("t.del_flag='0'").where(scope.orders("t.")),"coalesce(t.pay_time,t.create_time) desc,t.id desc",page,size);
            case "inquiries" -> db.page("id,kind,item_name,status,visit_date,reception_time,create_time",
                "trade_inquiry",f.where(scope.inquiries("")),"id desc",page,size);
            case "events" -> {
                var result = db.page("id,subject,target_id,action,actor,detail,next_time,create_time",
                    "trade_event",f.where(scope.events()),"id desc",page,size);
                // 旧的跟进记录可能在写入时未脱敏。
                var rows = (List<Map<String,Object>>) result.get("rows");
                rows.forEach(row -> maskFields(row,"detail"));
                yield result;
            }
            default -> throw new ServiceException("记录类型不存在",404);
        };
    }
}
