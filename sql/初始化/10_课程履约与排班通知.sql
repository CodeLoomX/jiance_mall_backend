-- 课程履约扩展。新建和升级共用，重复执行保留已有设置、学员回复和通知。
CREATE TABLE IF NOT EXISTS trade_course_policy (
 id TINYINT PRIMARY KEY, contact_hours SMALLINT NOT NULL, instructions VARCHAR(180) NOT NULL, version INT NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT IGNORE INTO trade_course_policy(id,contact_hours,instructions) VALUES (1,24,'教务将根据您的时间偏好和班级余位联系分班，具体安排以确认后的课表为准。');

CREATE TABLE IF NOT EXISTS trade_course_journey (
 order_id BIGINT PRIMARY KEY, preference VARCHAR(50), contact_hours SMALLINT, instructions VARCHAR(180),
 revision INT NOT NULL DEFAULT 0, reply VARCHAR(16) NOT NULL DEFAULT 'none', reason VARCHAR(180),
 subscribed_template VARCHAR(128), updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 KEY ix_reply (reply,order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS trade_schedule_notice (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, order_id BIGINT NOT NULL, revision INT NOT NULL,
 title VARCHAR(32) NOT NULL, content VARCHAR(500) NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 template_id VARCHAR(128), delivery VARCHAR(20) NOT NULL DEFAULT 'inbox', wx_result VARCHAR(40),
 tried_at DATETIME, UNIQUE KEY uk_notice(order_id,revision), KEY ix_dispatch(delivery,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 存量订单只开放未来排班的确认入口，不补发通知，不追溯新增联系承诺。
INSERT IGNORE INTO trade_course_journey(order_id,revision,reply)
SELECT o.id,1,'waiting' FROM trade_order o JOIN biz_course_schedule s ON s.id=o.schedule_id
 WHERE o.member_id IS NOT NULL AND o.assigned_at IS NOT NULL AND o.del_flag='0' AND o.order_status='scheduled'
 AND o.pay_status='paid' AND s.del_flag='0' AND TIMESTAMP(s.start_date,s.start_time)>TIMESTAMPADD(HOUR,8,UTC_TIMESTAMP());
