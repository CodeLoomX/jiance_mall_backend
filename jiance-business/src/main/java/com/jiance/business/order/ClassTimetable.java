package com.jiance.business.order;

import com.alibaba.fastjson2.JSON;
import com.jiance.business.course.domain.Lesson;
import com.jiance.common.exception.ServiceException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/** 所有课次均为北京时间，按 [开始, 结束) 检查，允许前后两节首尾相接。 */
public final class ClassTimetable {
    private ClassTimetable() {}

    // 同一学员可有多个订单，单独锁住目标班级不能避免两个班同时为该学员分配名额。
    public static void guard(TradeData db) {
        db.count("select id from biz_schedule_guard where id=1 for update");
    }

    public static List<Lesson> load(TradeData db, long id) {
        return db.list("""
            select date_format(starts_at,'%Y-%m-%d') day_text, date_format(starts_at,'%H:%i') begin_text,
                   date_format(ends_at,'%H:%i') end_text from biz_schedule_lesson where schedule_id=? order by starts_at
            """, id).stream().map(r -> new Lesson(LocalDate.parse(r.get("dayText").toString()),
                LocalTime.parse(r.get("beginText").toString()), LocalTime.parse(r.get("endText").toString()))).toList();
    }

    public static void validate(List<Lesson> lessons, LocalDate day, LocalTime start, int minimumDays) {
        if (lessons.isEmpty() || lessons.size()>366)
            throw new ServiceException("请安排 1 至 366 个上课时段",400);
        Lesson previous=null;
        for (var lesson : lessons) {
            if (lesson==null || lesson.date()==null || lesson.start()==null || lesson.end()==null ||
                    !lesson.end().isAfter(lesson.start()))
                throw new ServiceException("请补全每次上课的日期和起止时间，结束须晚于开始",400);
            if (previous==null && (!lesson.date().equals(day) || !lesson.start().equals(start)))
                throw new ServiceException("第一个课次须与开班时间一致",400);
            if (previous!=null && lesson.begins().isBefore(previous.finishes()))
                throw new ServiceException("请按时间先后排课，课次不能重叠",400);
            previous=lesson;
        }
        if (lessons.stream().map(Lesson::date).distinct().count()<minimumDays)
            throw new ServiceException("课程需要至少 "+minimumDays+" 个上课日，请补全课表",409);
    }

    public static void replace(TradeData db, long id, List<Lesson> lessons) {
        db.update("delete from biz_schedule_lesson where schedule_id=?",id);
        for (var lesson : lessons)
            db.update("insert into biz_schedule_lesson(schedule_id,starts_at,ends_at) values(?,?,?)",
                id,lesson.begins(),lesson.finishes());
    }

    /** 在同一短事务内校验写入后的整班名单。任一冲突均回滚本次编辑或分配。 */
    public static void check(TradeData db, long id) {
        var conflict=db.one("""
            select a.student_name, other.schedule_name, date_format(cur.starts_at,'%m-%d %H:%i') lesson_time
              from trade_order a
              join biz_schedule_lesson cur on cur.schedule_id=a.schedule_id
              join trade_order b on b.schedule_id<>a.schedule_id and b.del_flag='0'
               and b.seat_status in ('confirmed','held') and b.order_status in ('scheduled','pending_confirm')
               and (a.member_id=b.member_id or (a.student_name=b.student_name and a.student_phone=b.student_phone))
              join biz_course_schedule other on other.id=b.schedule_id and other.del_flag='0'
              left join biz_schedule_lesson x on x.schedule_id=b.schedule_id
             where a.schedule_id=? and a.del_flag='0' and a.seat_status in ('confirmed','held')
               and a.order_status in ('scheduled','pending_confirm')
               and ((x.starts_at<cur.ends_at and x.ends_at>cur.starts_at)
                    or (x.starts_at is null and other.start_date=date(cur.starts_at)))
             order by cur.starts_at,a.id limit 1
            """,id);
        if (conflict!=null && !conflict.isEmpty()) throw new ServiceException("排课冲突："+TradeData.maskText(String.valueOf(conflict.get("studentName")))
            +" "+conflict.get("lessonTime")+" 已有「"+conflict.get("scheduleName")+"」，请核对两班课表",409);
        var missing=db.one("""
            select max(cast(json_unquote(json_extract(snapshot,'$.trainingDays')) as unsigned)) required_days
            from trade_order where schedule_id=? and del_flag='0' and seat_status='confirmed'
              and order_status in ('scheduled','pending_confirm')
            having required_days>(select count(distinct date(starts_at)) from biz_schedule_lesson where schedule_id=?)
            """,id,id);
        if (missing!=null && !missing.isEmpty()) throw new ServiceException("已报名课程需要至少 "+missing.get("requiredDays")+" 个上课日，请补全班级课表",409);
    }

    public static void attach(TradeData db,Map<String,Object> order) {
        if (order.get("scheduleId")==null || !"course".equals(order.get("bizType"))) return;
        if ("completed".equals(order.get("orderStatus"))) {
            var data=JSON.parseObject(String.valueOf(order.get("snapshot")));
            order.put("lessons",data==null?List.of():data.getOrDefault("completedLessons",List.of()));
        } else if (!List.of("voided","refunded").contains(order.get("payStatus"))) {
            order.put("lessons",load(db, TradeData.number(order,"scheduleId")));
        }
    }

    public static void finish(TradeData db, long orderId, long scheduleId, String snapshot) {
        var lessons=load(db,scheduleId);
        var data=JSON.parseObject(snapshot);
        int minimum=data==null?1:Math.max(1,data.getIntValue("trainingDays"));
        if (lessons.stream().map(Lesson::date).distinct().count()<minimum)
            throw new ServiceException("请先到班级管理补齐 "+minimum+" 个上课日的起止时间",409);
        if (db.count("select count(*) from biz_schedule_lesson where schedule_id=? and ends_at>timestampadd(hour,8,utc_timestamp())",scheduleId)>0)
            throw new ServiceException("最后一课尚未结束，计划结束时间 "+lessons.get(lessons.size()-1).finishes().toString().replace('T',' '),409);
        var frozen=lessons.stream().map(l->Map.of("date",l.date().toString(),"start",l.start().toString(),"end",l.end().toString())).toList();
        db.update("""
            update trade_order o join biz_course_schedule s on o.schedule_id=s.id
            set o.start_date=s.start_date,o.start_time=s.start_time,o.schedule_name=s.schedule_name,o.location=s.location,
                o.snapshot=json_set(coalesce(o.snapshot,json_object()),'$.completedLessons',cast(? as json))
            where o.id=? and o.schedule_id=?
            """,JSON.toJSONString(frozen),orderId,scheduleId);
    }
}
