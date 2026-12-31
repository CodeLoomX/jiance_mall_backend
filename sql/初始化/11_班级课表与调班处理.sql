-- 课次、调班处理记录和结课快照。可重复执行，不为旧班级推测日期。
CREATE TABLE IF NOT EXISTS biz_schedule_lesson (
 schedule_id BIGINT NOT NULL, starts_at DATETIME NOT NULL, ends_at DATETIME NOT NULL,
 PRIMARY KEY(schedule_id,starts_at), KEY ix_lesson_time(starts_at, ends_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 仅串行化会改变课表或学员占位的短事务，覆盖同一人在不同班级并发分配的情况。
CREATE TABLE IF NOT EXISTS biz_schedule_guard (id TINYINT PRIMARY KEY) ENGINE=InnoDB;
INSERT IGNORE INTO biz_schedule_guard(id) VALUES(1);

CREATE TABLE IF NOT EXISTS trade_schedule_request (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, order_id BIGINT NOT NULL, revision INT NOT NULL,
 reason VARCHAR(180) NOT NULL, submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 outcome VARCHAR(24), resolved_at DATETIME, resolved_by VARCHAR(100),
 UNIQUE KEY uk_request(order_id,revision), KEY ix_unresolved(order_id,outcome)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO trade_schedule_request(order_id,revision,reason,submitted_at)
SELECT j.order_id,j.revision,coalesce(j.reason,''),j.updated_at FROM trade_course_journey j
JOIN trade_order t ON t.id=j.order_id WHERE j.reply='change' AND t.order_status='scheduled'
AND t.pay_status in ('paid','refunding') AND NOT EXISTS (
 SELECT 1 FROM trade_schedule_request r WHERE r.order_id=j.order_id AND r.outcome IS NULL);

-- 存量已结课订单以订单已保存的安排为准，缺项才读取当前班级。新单结课时写最终安排。
UPDATE trade_order t JOIN biz_course_schedule s ON t.schedule_id=s.id
SET t.start_date=coalesce(t.start_date,s.start_date), t.start_time=coalesce(t.start_time,s.start_time),
    t.schedule_name=coalesce(t.schedule_name,s.schedule_name), t.location=coalesce(t.location,s.location),
    t.snapshot=json_set(coalesce(t.snapshot,json_object()), '$.completedLessons',json_array())
WHERE t.order_status='completed' AND t.biz_type='course'
 AND json_extract(t.snapshot,'$.completedLessons') IS NULL;
