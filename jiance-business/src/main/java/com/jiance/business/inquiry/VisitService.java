package com.jiance.business.inquiry;

import com.jiance.business.order.TradeData;
import com.jiance.common.exception.ServiceException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.jiance.business.order.TradeData.*;

@Service
public class VisitService {
    public record Arrangement(String status, Integer visitVersion, String receptionTime, String receptionAddress,
                              String receptionNote, String note) {}
    private final TradeData db;

    public VisitService(TradeData db) {
        this.db=db;
    }

    static LocalDateTime appointment(String value, LocalDateTime now) {
        try {
            var at=LocalDateTime.parse(required(value,19,"接待时间").replace(' ','T'));
            if (at.isBefore(now)) throw new ServiceException("接待时间不能早于当前时间",400);
            return at;
        } catch (java.time.DateTimeException e) {
            throw new ServiceException("请选择有效的接待时间",400);
        }
    }

    @Transactional
    public void arrange(long id, Arrangement body, String actor) {
        var row=db.one("select * from trade_inquiry where id=? and kind='visit' for update",id);
        if (row==null) throw new ServiceException("预约不存在",404);
        if (body.visitVersion()==null || number(row,"visitVersion")!=body.visitVersion()
            || !Set.of("pending","confirmed").contains(row.get("status")))
            throw new ServiceException("预约已更新，请刷新后再处理",409);
        String status=required(body.status(),20,"办理状态");
        String action;
        String note=clean(body.note(),400);
        boolean confirmed="confirmed".equals(row.get("status"));
        var now=LocalDateTime.now(ZoneId.of("Asia/Shanghai")).withNano(0);
        if ("confirmed".equals(status)) {
            var time=appointment(body.receptionTime(),now);
            var address=required(body.receptionAddress(),255,"接待地址");
            var message=clean(body.receptionNote(),300);
            db.update("""
                update trade_inquiry set status='confirmed',reception_time=?,reception_address=?,reception_note=?,
                visit_version=visit_version+1 where id=?
                """,time,address,message,id);
            action=confirmed?"调整接待":"确认接待";
            note=time.toString().replace('T',' ')+(note.isEmpty()?"":" · "+note);
        } else {
            if ("cancelled".equals(status)) {
                action="取消预约";
                note=required(note,400,"取消原因");
            } else if ("arrived".equals(status) && confirmed) {
                if (row.get("receptionTime").toString().substring(0,10).compareTo(now.toLocalDate().toString())>0)
                    throw new ServiceException("请先调整接待时间到实际到访日期",409);
                action="登记到访";
            } else throw new ServiceException("请先确认接待安排",409);
            db.update("update trade_inquiry set status=?,visit_version=visit_version+1 where id=?",status,id);
        }
        db.event("inquiry",id,(Long)row.get("memberId"),actor,action,note);
    }

    @Transactional
    public void cancel(long member,long id,Integer version) {
        Map<String,Object> row=db.one("select * from trade_inquiry where id=? and member_id=? for update",id,member);
        if (row==null) throw new ServiceException("申请不存在",404);
        boolean visit="visit".equals(row.get("kind"));
        if (visit) {
            boolean confirmed="confirmed".equals(row.get("status"));
            if ((!confirmed && !"pending".equals(row.get("status"))) ||
                    (version==null ? confirmed || number(row,"visitVersion")!=0 : version!=number(row,"visitVersion")))
                throw new ServiceException("预约已更新，请刷新后再确认",409);
            db.update("update trade_inquiry set status='cancelled',visit_version=visit_version+1 where id=?",id);
        } else {
            if (!"pending".equals(row.get("status"))) throw new ServiceException("申请已处理，请刷新记录",409);
            db.update("update trade_inquiry set status='closed' where id=?",id);
        }
        db.event("inquiry",id,member,"本人",visit?"取消预约":"取消申请","");
    }
}
