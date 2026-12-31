package com.jiance.business.order;

import com.jiance.business.wechat.WeChatIdentity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.Map;

/** 每个版本至多消费一次该订单的模板授权。网络结果不明时保留记录供人工核实。 */
@Component
public class ScheduleMessenger {
    private final TradeData db;
    private final WeChatIdentity wx;
    private final PaymentMode mode;
    private final String template;
    private final String courseField, timeField, placeField;

    public ScheduleMessenger(TradeData db,WeChatIdentity wx,PaymentMode mode,
        @Value("${JIANCE_SCHEDULE_TEMPLATE:}") String template,
        @Value("${JIANCE_SCHEDULE_COURSE_FIELD:thing1}") String courseField,
        @Value("${JIANCE_SCHEDULE_TIME_FIELD:time2}") String timeField,
        @Value("${JIANCE_SCHEDULE_PLACE_FIELD:thing3}") String placeField) {
        this.db=db;
        this.wx=wx;
        this.mode=mode;
        this.template=template.trim();
        this.courseField=courseField;
        this.timeField=timeField;
        this.placeField=placeField;
    }

    public boolean enabled() {
        return !mode.local() && wx.configured() && !template.isBlank()
            && courseField.matches("thing[0-9]+") && timeField.matches("time[0-9]+")
            && placeField.matches("thing[0-9]+") && !courseField.equals(placeField);
    }
    public String appid() { return wx.appId(); }
    public String template() { return template; }

    static String shortText(Object raw) {
        String s=String.valueOf(raw).replaceAll("[\\r\\n]+"," ");
        return s.substring(0,s.offsetByCodePoints(0,Math.min(20,s.codePointCount(0,s.length()))));
    }

    @Scheduled(fixedDelay=15000, initialDelay=15000)
    public void sendPending() {
        if (!enabled()) return;
        db.update("update trade_schedule_notice set delivery='unknown' where delivery='sending' and tried_at<date_sub(now(),interval 5 minute)");
        for (var task:db.list("select id from trade_schedule_notice where delivery='queued' order by id limit 15")) {
            Object id=task.get("id");
            if (db.update("update trade_schedule_notice set delivery='sending',tried_at=now() where id=? and delivery='queued'",id)!=1) continue;
            var row=db.one("""
                select m.openid,t.order_no,t.item_name,s.location,s.start_date,s.start_time
                from trade_schedule_notice n join trade_order t on t.id=n.order_id
                join trade_course_journey j on j.order_id=t.id and j.revision=n.revision
                join trade_member m on m.id=t.member_id join biz_course_schedule s on s.id=t.schedule_id
                where n.id=? and m.appid=? and n.template_id=? and t.order_status='scheduled'
                  and t.pay_status='paid' and t.del_flag='0' and m.del_flag='0' and s.del_flag='0'
                  and timestamp(s.start_date,s.start_time)>timestampadd(hour,8,utc_timestamp())
                """,id,appid(),template);
            String state="skipped", result=null;
            if (row!=null) {
                try {
                    String time=row.get("startDate")+" "+String.valueOf(row.get("startTime")).substring(0,5);
                    var data=Map.of(courseField,Map.of("value",shortText(row.get("itemName"))),
                        timeField,Map.of("value",time),placeField,Map.of("value",shortText(row.get("location"))));
                    int code=wx.sendSchedule(Map.of("touser",row.get("openid"),"template_id",template,
                        "miniprogram_state",mode.rehearsal()?"trial":"formal","page","pages/mine/detail?id="+row.get("orderNo"),"data",data));
                    state=code==0?"sent":"failed";
                    result=String.valueOf(code);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (IOException | RuntimeException ex) {
                    state="unknown";
                }
            }
            db.update("update trade_schedule_notice set delivery=?,wx_result=? where id=?",state,result,id);
        }
    }
}
