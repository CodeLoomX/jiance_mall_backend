CREATE TABLE IF NOT EXISTS biz_product (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 source_key VARCHAR(64) UNIQUE,
 name VARCHAR(100) NOT NULL, category VARCHAR(40) NOT NULL,
 home_tag VARCHAR(60) NOT NULL DEFAULT '', tags VARCHAR(250) NOT NULL DEFAULT '',
 sub_label VARCHAR(100) NOT NULL DEFAULT '', icon_url VARCHAR(500) NOT NULL DEFAULT '', icon_type VARCHAR(30) NOT NULL DEFAULT 'monitor',
 intro VARCHAR(800) NOT NULL, content TEXT, specs JSON NOT NULL,
 price_label VARCHAR(60) NOT NULL DEFAULT '', price_fen INT NULL, unit VARCHAR(30) NOT NULL DEFAULT '',
 delivery_desc VARCHAR(500) NOT NULL DEFAULT '', online_pay_enabled TINYINT NOT NULL DEFAULT 0,
 advisor_name VARCHAR(50) NOT NULL DEFAULT '', advisor_phone VARCHAR(32) NOT NULL DEFAULT '',
 advisor_wechat VARCHAR(80) NOT NULL DEFAULT '', qrcode_url VARCHAR(500) NOT NULL DEFAULT '',
 shortcut TINYINT DEFAULT NULL UNIQUE, is_home_recommend TINYINT NOT NULL DEFAULT 0, sort_order INT NOT NULL DEFAULT 10,
 status CHAR(1) NOT NULL DEFAULT '0', del_flag CHAR(1) NOT NULL DEFAULT '0',
 version INT NOT NULL DEFAULT 0, sale_version INT NOT NULL DEFAULT 1,
 create_by VARCHAR(64), create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
 update_by VARCHAR(64), update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 KEY idx_product_public(status,del_flag,sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS trade_member (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 appid VARCHAR(64) COLLATE utf8mb4_bin NOT NULL, openid VARCHAR(128) COLLATE utf8mb4_bin NOT NULL, unionid VARCHAR(128) COLLATE utf8mb4_bin,
 nickname VARCHAR(60), avatar_url VARCHAR(500), real_name VARCHAR(50), phone VARCHAR(20), gender VARCHAR(10),
 company VARCHAR(120) NOT NULL DEFAULT '', customer_tags JSON,
 phone_source VARCHAR(16), phone_verified_at DATETIME, profile_version INT NOT NULL DEFAULT 0,
 status CHAR(1) NOT NULL DEFAULT '1', del_flag CHAR(1) NOT NULL DEFAULT '0', session_version INT NOT NULL DEFAULT 0,
 remark VARCHAR(500), create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, last_login_time DATETIME, last_active_time DATETIME, deleted_at DATETIME,
 UNIQUE KEY uk_mp_identity(appid,openid), KEY idx_member_phone(phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS trade_order (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, order_no VARCHAR(40) NOT NULL UNIQUE,
 member_id BIGINT, source_inquiry_id BIGINT, request_key VARCHAR(64) COLLATE utf8mb4_bin NOT NULL,
 biz_type VARCHAR(16) NOT NULL, course_id BIGINT, schedule_id BIGINT, product_id BIGINT,
 item_name VARCHAR(120) NOT NULL, schedule_name VARCHAR(120), start_date DATE, start_time TIME,
 assigned_at DATETIME NULL COMMENT '本次教务排班时间',
 location VARCHAR(255), teaching_mode VARCHAR(60), snapshot JSON NOT NULL, sale_version INT NOT NULL,
 student_name VARCHAR(50) NOT NULL, student_phone VARCHAR(20) NOT NULL,
 contact_version INT NOT NULL, confirmed_at DATETIME NOT NULL, buyer_remark VARCHAR(300),
 amount_fen INT NOT NULL, paid_fen INT NOT NULL DEFAULT 0, pay_method VARCHAR(16) NOT NULL DEFAULT 'mock',
 pay_status VARCHAR(20) NOT NULL, order_status VARCHAR(24) NOT NULL, seat_status VARCHAR(16) NOT NULL,
 create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, expire_time DATETIME NOT NULL, pay_time DATETIME,
 close_time DATETIME, close_reason VARCHAR(80), refund_time DATETIME, delivery_note VARCHAR(500),
 del_flag CHAR(1) NOT NULL DEFAULT '0', update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 active_schedule BIGINT GENERATED ALWAYS AS (IF(seat_status IN ('held','confirmed'), schedule_id, NULL)) STORED,
 UNIQUE KEY uk_order_source(source_inquiry_id), KEY idx_order_pay_time(pay_time),
 UNIQUE KEY uk_member_schedule(member_id,active_schedule),
 UNIQUE KEY uk_member_request(member_id,request_key),
 KEY idx_order_schedule(schedule_id,pay_status), KEY idx_order_product(product_id), KEY idx_order_expire(pay_status,expire_time),
 KEY idx_order_phone(student_phone),
 CONSTRAINT chk_order_receipt CHECK (
   student_phone<>'' AND student_name<>'' AND (
     (amount_fen>0 AND pay_status<>'unrecorded')
     OR (pay_method='offline' AND amount_fen=0 AND paid_fen=0 AND pay_time IS NULL AND (
       (pay_status='unrecorded' AND order_status IN ('pending_schedule','pending_confirm','pending_delivery','scheduled','completed'))
       OR (pay_status='voided' AND order_status='voided')
     ))
   )
 ),
 CONSTRAINT chk_order_item CHECK (
   (biz_type='course' AND course_id IS NOT NULL AND product_id IS NULL
      AND (schedule_id IS NOT NULL OR (seat_status='none' AND order_status IN ('pending_schedule','refunded','voided','closed'))))
   OR (biz_type='product' AND course_id IS NULL AND schedule_id IS NULL AND product_id IS NOT NULL)
 )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS trade_inquiry (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, member_id BIGINT, request_key VARCHAR(64) COLLATE utf8mb4_bin NOT NULL UNIQUE,
 kind VARCHAR(20) NOT NULL, item_id BIGINT, item_name VARCHAR(120) NOT NULL, name VARCHAR(50) NOT NULL, phone VARCHAR(20) NOT NULL,
 detail VARCHAR(500), visit_date DATE, status VARCHAR(20) NOT NULL DEFAULT 'pending',
 create_time DATETIME DEFAULT CURRENT_TIMESTAMP, update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 KEY idx_inquiry_created(create_time), KEY idx_inquiry_member(member_id), KEY idx_inquiry_phone(phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS trade_event (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, subject VARCHAR(16) NOT NULL, target_id BIGINT NOT NULL, member_id BIGINT,
 actor VARCHAR(80) NOT NULL, action VARCHAR(50) NOT NULL, detail VARCHAR(500) NOT NULL DEFAULT '',
 next_time DATETIME, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 KEY idx_event_subject(subject,target_id,id), KEY idx_event_member(member_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

INSERT INTO sys_menu SELECT 2100, '客户服务', 0, 3, 'trade', NULL, '', '', 1, 0, 'M', '0', '0', '', 'peoples', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2100);
INSERT INTO sys_menu SELECT 2031, '产品商城', 2000, 4, 'product', 'product/index', '', '', 1, 0, 'C', '0', '0', 'business:product:list', 'shopping', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2031);
INSERT INTO sys_menu SELECT 2032, '商品详情', 2031, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:product:query', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2032);
INSERT INTO sys_menu SELECT 2033, '新增商品', 2031, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:product:add', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2033);
INSERT INTO sys_menu SELECT 2034, '修改商品', 2031, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:product:edit', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2034);
INSERT INTO sys_menu SELECT 2035, '删除商品', 2031, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:product:remove', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2035);
INSERT INTO sys_menu SELECT 2036, '商品上下架', 2031, 5, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:product:publish', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2036);
INSERT INTO sys_menu SELECT 2101, '订单跟进', 2100, 1, 'order', 'order/index', '', '', 1, 0, 'C', '0', '0', 'business:order:list', 'list', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2101);
INSERT INTO sys_menu SELECT 2102, '订单详情', 2101, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:order:query', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2102);
INSERT INTO sys_menu SELECT 2103, '联系跟进', 2101, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:order:follow', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2103);
INSERT INTO sys_menu SELECT 2104, '排班与交付', 2101, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:order:handle', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2104);
INSERT INTO sys_menu SELECT 2105, '退款审核', 2101, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:order:refund', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2105);
INSERT INTO sys_menu SELECT 2106, '查看联系电话', 2101, 5, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:order:phone', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2106);
INSERT INTO sys_menu SELECT 2121, '小程序用户', 2100, 2, 'customer', 'customer/index', '', '', 1, 0, 'C', '0', '0', 'business:customer:list', 'user', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2121);
INSERT INTO sys_menu SELECT 2122, '用户详情', 2121, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:customer:query', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2122);
INSERT INTO sys_menu SELECT 2123, '用户备注', 2121, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:customer:remark', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2123);
INSERT INTO sys_menu SELECT 2124, '拉黑与解黑', 2121, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:customer:block', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2124);
INSERT INTO sys_menu SELECT 2125, '删除用户', 2121, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:customer:remove', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2125);
INSERT INTO sys_menu SELECT 2126, '查看联系电话', 2121, 5, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:customer:phone', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2126);
INSERT INTO sys_menu SELECT 2127, '操作日志', 2121, 6, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:customer:log', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2127);
UPDATE sys_menu SET order_num=4 WHERE menu_id=1 AND path='system' AND order_num=3;
UPDATE sys_menu SET order_num=5 WHERE menu_id=2 AND path='monitor' AND order_num=4;
INSERT INTO sys_menu SELECT 2128, '维护单位与标签', 2121, 7, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:customer:edit', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2128 OR perms='business:customer:edit');
INSERT INTO sys_menu SELECT 2129, '导出客户', 2121, 8, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:customer:export', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2129 OR perms='business:customer:export');
INSERT INTO sys_menu SELECT 2107, '线下补录', 2101, 6, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:order:manual', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2107 OR perms='business:order:manual');
INSERT INTO sys_menu SELECT 2108, '撤销线下补录', 2101, 7, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:order:void', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2108 OR perms='business:order:void');
INSERT INTO sys_menu SELECT 2109, '导出订单', 2101, 8, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:order:export', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2109 OR perms='business:order:export');
INSERT INTO sys_menu SELECT 2110, '导出联系申请', 2101, 9, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:inquiry:export', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2110 OR perms='business:inquiry:export');
INSERT INTO sys_menu SELECT 2027, '导出学员名单', 2021, 7, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:export', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2027 OR perms='business:course:schedule:export');
INSERT INTO sys_menu SELECT 2130, '查看运营看板', 2100, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dashboard:view', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2130 OR perms='dashboard:view');
