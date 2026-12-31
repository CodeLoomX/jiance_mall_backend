package com.jiance.business.order;

import com.jiance.common.exception.ServiceException;
import java.util.*;
import static com.jiance.business.order.TradeData.*;

/** 所有变更在持有对应订单锁的业务事务内写入。通知在提交后独立发送。 */
public final class CourseJourney {
    private CourseJourney() {}
    public static final List<String> TIMES = List.of("工作日","周末","晚间","时间灵活");

    static String preference(String value) {
        String result = clean(value, 50);
        if (!result.isEmpty() && !TIMES.contains(result)) throw new ServiceException("请选择有效的上课时间偏好",400);
        return result;
    }

    static Map<String,Object> policy(TradeData db) {
        return db.one("select contact_hours,instructions,version from trade_course_policy where id=1");
    }

    static void book(TradeData db,long id,Map<String,Object> policy,String preference) {
        db.update("""
            insert into trade_course_journey(order_id,preference,contact_hours,instructions) values(?,?,?,?)
            """,id,preference(preference),policy.get("contactHours"),policy.get("instructions"));
    }

    public static void changed(TradeData db,long id,String title,String content,String reply) {
        db.update("""
            insert into trade_course_journey(order_id,revision,reply) values(?,1,?)
            on duplicate key update revision=revision+1,reply=?,reason=null
            """, id,reply,reply);
        db.update("""
            insert into trade_schedule_notice(order_id,revision,title,content,template_id,delivery)
            select j.order_id,j.revision,?,?,j.subscribed_template,
                if(j.subscribed_template is not null and o.member_id is not null and o.schedule_id is not null,'queued','inbox')
            from trade_course_journey j join trade_order o on o.id=j.order_id where j.order_id=?
            """,title,clean(content,500),id);
        db.update("update trade_course_journey set subscribed_template=null where order_id=? and subscribed_template is not null and ?<>'none'",id,reply);
    }

    static boolean hasRequest(TradeData db,long id) {
        return db.count("select count(*) from trade_schedule_request where order_id=? and outcome is null",id)>0;
    }

    static void resolve(TradeData db,long id,String action,String actor) {
        db.update("update trade_schedule_request set outcome=?,resolved_by=?,resolved_at=now() where order_id=? and outcome is null",
            action, actor, id);
    }

    public static void reschedule(TradeData db, long plan, String description) {
        var rows=db.list("""
            select id,member_id from trade_order where schedule_id=? and del_flag='0'
              and order_status='scheduled' and seat_status='confirmed' order by id for update
            """,plan);
        for (var row:rows) {
            long id = number(row,"id");
            // 改课表要求重新确认，但未答复的调班诉求独立保留。
            var pending=db.one("select reason from trade_schedule_request where order_id=? and outcome is null",id);
            changed(db,id,"班级安排变更",description,pending==null?"waiting":"change");
            if (pending!=null)
                db.update("update trade_course_journey set reason=? where order_id=?",pending.get("reason"),id);
            db.event("order",id,(Long)row.get("memberId"),"教务","班级安排变更",description);
        }
    }

    static void details(TradeData db,Map<String,Object> row,long id, boolean admin) {
        if (!"course".equals(row.get("bizType"))) return;
        ClassTimetable.attach(db,row);
        var journey=db.one("""
            select j.preference,j.contact_hours,j.instructions,j.revision,j.reply,j.reason,
            (j.subscribed_template is not null) subscribed,
            date_add(coalesce(o.pay_time,o.create_time),interval j.contact_hours hour) contact_by,
            (select max(create_time) from trade_event where target_id=o.id and subject='order' and action='联系跟进') contacted_at
            from trade_order o left join trade_course_journey j on j.order_id=o.id where o.id=?
            """,id);
        if (journey==null) return;
        if (admin) maskFields(journey,"reason");
        row.put("journey",journey);
        row.put("notices",db.list("select title,content,created_at,revision"+(admin?",delivery,wx_result":"")+
            " from trade_schedule_notice where order_id=? order by revision desc limit 20",id));
    }
}
