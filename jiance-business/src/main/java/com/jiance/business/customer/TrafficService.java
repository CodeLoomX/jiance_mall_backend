package com.jiance.business.customer;

import com.jiance.business.customer.MemberSessions.Session;
import com.jiance.business.order.TradeData;
import com.jiance.common.core.domain.AjaxResult;
import com.jiance.common.exception.ServiceException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.jiance.business.order.TradeData.number;

@Service
public class TrafficService {
    private static final Pattern ID = Pattern.compile("[a-f0-9]{32}");
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final String NOW = "date_add(utc_timestamp(),interval 8 hour)";
    private static final String CUTOFF = "date_sub(" + NOW + ",interval 30 day)";
    private static final String FIRST_DAY = "date_sub(date(" + NOW + "),interval 29 day)";
    private static final String PERIOD = "t.event_type='visit' and t.started_at>=? and t.started_at<? and t.started_at>" + CUTOFF;
    private final TradeData db;

    public TrafficService(TradeData db) {
        this.db = db;
    }

    public record Visit(String visitorId, String sessionId, String entryPage) {}

    // 只保存约定的入口名称，分享参数、搜索词及订单编号都不入库。
    static String pageName(String path) {
        return switch (Objects.toString(path, "")) {
            case "pages/home/index" -> "首页";
            case "pages/home/company" -> "企业简介";
            case "pages/home/notice", "pages/home/notices" -> "公告";
            case "pages/course/index" -> "认证课程";
            case "pages/course/detail" -> "课程详情";
            case "pages/mall/index" -> "产品商城";
            case "pages/mall/detail" -> "商品详情";
            case "pages/academy/index" -> "工匠学院";
            case "pages/academy/intro" -> "学院介绍";
            case "pages/academy/player" -> "宣传视频";
            case "pages/mine/index" -> "我的";
            case "pages/mine/login" -> "账号登录";
            case "pages/mine/edit" -> "个人资料";
            case "pages/mine/privacy", "pages/mine/privacy-guide" -> "隐私设置";
            case "pages/mine/checkout" -> "确认订单";
            case "pages/mine/records", "pages/mine/detail" -> "我的订单";
            default -> "其他入口";
        };
    }

    // 唯一键使重试、前台心跳和同场登录只更新一条访问。迟到的访客请求不能覆盖会员记录。
    public void report(Visit visit, Session member, String ip) {
        if (visit == null || !ID.matcher(Objects.toString(visit.visitorId(),"")).matches()
                || !ID.matcher(Objects.toString(visit.sessionId(),"")).matches()) {
            throw new ServiceException("访问标识无效",400);
        }
        Long id = member == null ? null : member.id();
        db.update("""
            insert into mp_traffic(event_type,visitor_hash,session_hash,member_id,entry_page,ip,started_at,last_seen_at)
            values('visit',unhex(sha2(?,256)),unhex(sha2(?,256)),?,?,inet6_aton(?),%s,%s)
            on duplicate key update
              last_seen_at=if(member_id is null or member_id=?,%s,last_seen_at),
              ip=if(member_id is null or member_id=?,inet6_aton(?),ip),
              member_id=coalesce(member_id,?)
            """.formatted(NOW,NOW,NOW),visit.visitorId(),visit.visitorId()+":"+visit.sessionId(),
            id,pageName(visit.entryPage()),ip,id,id,ip,id);
    }

    // 与成功登录事件处于同一事务。登录无需依赖可选的访客统计。
    static void recordLogin(TradeData db, long memberId, String ip) {
        db.update("""
            insert into mp_traffic(event_type,member_id,ip,started_at,last_seen_at)
            values('login',?,inet6_aton(?),%s,%s)
            """.formatted(NOW,NOW),memberId,ip);
    }

    static String maskIp(Object value) {
        if (value == null) return null;
        String ip = value.toString();
        if (ip.contains(":")) {
            if (ip.startsWith("::ffff:") && ip.contains(".")) return maskIp(ip.substring(7));
            // INET6_NTOA 已标准化并压缩连续的零，前缀不足三组时不显示后缀。
            int compressed = ip.indexOf("::");
            String prefix = compressed < 0 ? ip : ip.substring(0,compressed);
            if (prefix.isEmpty()) return "::*";
            String[] parts = prefix.split(":");
            return String.join(":",Arrays.copyOf(parts,Math.min(parts.length,3))) + ":*";
        }
        int last = ip.lastIndexOf('.');
        return last > 0 ? ip.substring(0,last+1)+"*" : null;
    }

    private static LocalDate parse(String value, LocalDate fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return LocalDate.parse(value);
        } catch (java.time.format.DateTimeParseException e) {
            throw new ServiceException("访问日期格式无效",400);
        }
    }

    @Transactional(readOnly=true)
    @SuppressWarnings("unchecked")
    public AjaxResult visits(String from, String to, String kind, int page, int size) {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate first = parse(from,today);
        LocalDate last = parse(to,today);
        if (first.isBefore(today.minusDays(29)) || last.isAfter(today) || last.isBefore(first)) {
            throw new ServiceException("请选择近 30 天内的访问日期",400);
        }
        String start = first.toString(), end = last.plusDays(1).toString();
        var filter = new TradeData.Filter().where(PERIOD,start,end);
        switch (kind) {
            case "member" -> filter.where("t.member_id is not null");
            case "guest" -> filter.where("t.member_id is null");
            case "all" -> { }
            default -> throw new ServiceException("访问身份无效",400);
        }
        var summary = db.one("""
            select count(*) sessions,count(distinct visitor_hash) visitors,
                count(distinct case when member_id is not null then visitor_hash end) member_visitors
            from mp_traffic t where
            """ + PERIOD,start,end);
        summary.put("guestVisitors",number(summary,"visitors")-number(summary,"memberVisitors"));
        var result = db.page("""
            t.id,left(hex(t.visitor_hash),10) visitor_no,m.id member_id,
            if(t.member_id is null,'guest','member') kind,
            coalesce(nullif(m.real_name,''),nullif(m.nickname,'')) member_name,
            t.entry_page,inet6_ntoa(t.ip) ip,t.started_at,t.last_seen_at
            ""","mp_traffic t left join trade_member m on m.id=t.member_id and m.del_flag='0'",
            filter,"t.started_at desc,t.id desc",page,size);
        var rows = (List<Map<String,Object>>) result.get("rows");
        rows.forEach(row -> row.put("ip",maskIp(row.get("ip"))));
        return result.put("summary",summary);
    }

    public Map<String,Object> readIp(long id) {
        var row = db.one("select inet6_ntoa(ip) ip from mp_traffic where id=? and ip is not null and started_at>"+CUTOFF,id);
        if (row == null) throw new ServiceException("IP 记录已过期或不存在",404);
        return row;
    }

    // 只查当前分页内的微信用户。历史登录次数沿用成功登录日志，访问次数不含到访预约。
    static void attachStats(TradeData db, Map<Long,Map<String,Object>> rows) {
        var ids = rows.entrySet().stream().filter(e -> "wechat".equals(e.getValue().get("customerSource")))
            .map(Map.Entry::getKey).toList();
        if (ids.isEmpty()) return;
        var marks = String.join(",",Collections.nCopies(ids.size(),"?"));
        var stats = db.list("""
            select m.id,
              (select count(*) from trade_event e where e.subject='member' and e.target_id=m.id and e.action='登录') login_count,
              (select count(*) from mp_traffic v where v.member_id=m.id and v.event_type='visit' and v.started_at>=%3$s) access_count,
              a.last_seen_at last_access_time,a.id last_access_ip_id,inet6_ntoa(a.ip) last_access_ip,
              l.id last_login_ip_id,inet6_ntoa(l.ip) last_login_ip
            from trade_member m
            left join mp_traffic a on a.id=(select id from mp_traffic where member_id=m.id and event_type='visit'
                and started_at>=%3$s order by last_seen_at desc,id desc limit 1)
            left join mp_traffic l on l.id=(select id from mp_traffic where member_id=m.id and event_type='login'
                and started_at>%1$s order by last_seen_at desc,id desc limit 1)
            where m.id in (%2$s)
            """.formatted(CUTOFF,marks,FIRST_DAY),ids.toArray());
        for (var row:stats) {
            var target = rows.get(number(row,"id"));
            row.remove("id");
            for (var key:List.of("lastAccessIp","lastLoginIp")) row.put(key,maskIp(row.get(key)));
            target.putAll(row);
        }
    }

    @Scheduled(fixedDelay=60000, initialDelay=15000)
    public void purge() {
        // 读取时已过滤过期明细，按索引小批量清理，避免一次长时间锁表。
        int deleted;
        do {
            deleted = db.update("delete from mp_traffic where started_at<="+CUTOFF+" order by started_at limit 1000");
        } while (deleted == 1000);
    }
}
