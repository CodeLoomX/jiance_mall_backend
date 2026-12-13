-- 在已安装 content、course 的数据库执行，执行前请备份业务表与菜单。兼容 MySQL 8。
SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS biz_course_category (
    code VARCHAR(30) NOT NULL PRIMARY KEY,
    name VARCHAR(60) NOT NULL,
    icon_url VARCHAR(500) NOT NULL DEFAULT '',
    sort_order INT NOT NULL DEFAULT 10,
    status CHAR(1) NOT NULL DEFAULT '1',
    shortcut TINYINT DEFAULT NULL COMMENT '首页快捷位 1/2，NULL 表示未分配',
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    UNIQUE KEY uk_category_shortcut (shortcut)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

INSERT INTO biz_course_category (code,name,icon_url,sort_order,shortcut)
SELECT 'H3C','H3C','/static/images/icons/h3c.png',1,1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM biz_course_category WHERE code='H3C');
INSERT INTO biz_course_category (code,name,icon_url,sort_order,shortcut)
SELECT 'RedHat','红帽','/static/images/icons/redhat.png',2,2 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM biz_course_category WHERE code='RedHat');

CREATE TABLE IF NOT EXISTS biz_schedule_history (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    schedule_id BIGINT NOT NULL,
    version INT NOT NULL,
    arrangement JSON NOT NULL,
    changed_by VARCHAR(64) NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_schedule_version (schedule_id,version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

SET @missing = NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='biz_course' AND column_name='total_hours');
SET @initial_course_migration = @missing;
SET @ddl = IF(@missing, 'ALTER TABLE biz_course ADD COLUMN total_hours INT NULL', 'DO 0');
PREPARE migration FROM @ddl;
EXECUTE migration;
DEALLOCATE PREPARE migration;
SET @missing = NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='biz_course' AND column_name='training_days');
SET @ddl = IF(@missing, 'ALTER TABLE biz_course ADD COLUMN training_days INT NULL', 'DO 0');
PREPARE migration FROM @ddl;
EXECUTE migration;
DEALLOCATE PREPARE migration;
SET @missing = NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='biz_course' AND column_name='teaching_mode');
SET @ddl = IF(@missing, 'ALTER TABLE biz_course ADD COLUMN teaching_mode VARCHAR(20) NULL', 'DO 0');
PREPARE migration FROM @ddl;
EXECUTE migration;
DEALLOCATE PREPARE migration;
SET @missing = NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='biz_course' AND column_name='class_type');
SET @ddl = IF(@missing, 'ALTER TABLE biz_course ADD COLUMN class_type VARCHAR(60) NULL', 'DO 0');
PREPARE migration FROM @ddl;
EXECUTE migration;
DEALLOCATE PREPARE migration;
SET @missing = NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='biz_course_schedule' AND column_name='start_time');
SET @ddl = IF(@missing, 'ALTER TABLE biz_course_schedule ADD COLUMN start_time TIME NULL', 'DO 0');
PREPARE migration FROM @ddl;
EXECUTE migration;
DEALLOCATE PREPARE migration;
SET @missing = NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='biz_course_schedule' AND column_name='deadline');
SET @ddl = IF(@missing, 'ALTER TABLE biz_course_schedule ADD COLUMN deadline DATETIME NULL', 'DO 0');
PREPARE migration FROM @ddl;
EXECUTE migration;
DEALLOCATE PREPARE migration;
SET @missing = NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='biz_course_schedule' AND column_name='enrollment_open');
SET @ddl = IF(@missing, 'ALTER TABLE biz_course_schedule ADD COLUMN enrollment_open TINYINT NOT NULL DEFAULT 0', 'DO 0');
PREPARE migration FROM @ddl;
EXECUTE migration;
DEALLOCATE PREPARE migration;
UPDATE biz_course_schedule SET enrollment_open=(enroll_status<>'closed'),update_time=update_time WHERE @missing;
ALTER TABLE biz_course
    ALTER COLUMN status SET DEFAULT '0',
    MODIFY category VARCHAR(30) NOT NULL COMMENT '认证类别编码',
    MODIFY delivery_desc VARCHAR(100) DEFAULT '' COMMENT '班型补充说明';
ALTER TABLE biz_course_schedule ALTER COLUMN enroll_status SET DEFAULT 'closed';

UPDATE biz_course
SET total_hours=CAST(SUBSTRING_INDEX(hours_desc,'课时',1) AS UNSIGNED),
    training_days=IF(hours_desc LIKE '%天%', CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(hours_desc,'（',-1),'天',1) AS UNSIGNED),NULL),
    update_time=update_time
WHERE total_hours IS NULL AND hours_desc REGEXP '^[1-9][0-9]{0,5}课时(（[1-9][0-9]{0,5}天）)?$';
UPDATE biz_course SET teaching_mode='线下实训', update_time=update_time
WHERE teaching_mode IS NULL AND delivery_desc LIKE '线下实训%';
UPDATE biz_course SET short_title=name, update_time=update_time
WHERE @initial_course_migration AND ((name='H3CNE 认证培训' AND short_title='H3CNE / H3CSE 认证班')
   OR (name='红帽 RHCE 认证培训' AND short_title='红帽 RHCE / RHCSE 认证班'));
INSERT INTO sys_menu SELECT 2001, '认证类别', 2000, 1, 'category', 'course/category', '', '', 1, 0, 'C', '0', '0', 'business:course:category:list', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2001);
INSERT INTO sys_menu SELECT 2002, '新增类别', 2001, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:category:add', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2002);
INSERT INTO sys_menu SELECT 2003, '修改类别', 2001, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:category:edit', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2003);
INSERT INTO sys_menu SELECT 2004, '删除类别', 2001, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:category:remove', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2004);
INSERT INTO sys_menu SELECT 2026, '查看学员名单', 2021, 6, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:students', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2026);

-- 仅转换确切识别的原始配置，保留原展示文本和其他 JSON 字段。其余格式在编辑器预填或提示复核。
UPDATE cms_intro_config
SET content_json=JSON_SET(content_json,'$.serviceHours',JSON_ARRAY(
    JSON_OBJECT('day',1,'start','09:00','end','18:30'),
    JSON_OBJECT('day',2,'start','09:00','end','18:30'),
    JSON_OBJECT('day',3,'start','09:00','end','18:30'),
    JSON_OBJECT('day',4,'start','09:00','end','18:30'),
    JSON_OBJECT('day',5,'start','09:00','end','18:30'),
    JSON_OBJECT('day',6,'start','09:00','end','18:30'),
    JSON_OBJECT('day',7,'start','09:00','end','18:30')
)), update_time=update_time
WHERE config_key='company_profile' AND content_json->'$.serviceHours' IS NULL
  AND content_json->>'$.workHours'='周一至周日 09:00 - 18:30';

-- 核对清单。未知文本保留原值，旧班期须补录开班时刻后才能占位。
SELECT id,name,category,price_fen,hours_desc FROM biz_course WHERE del_flag='0' AND (total_hours IS NULL OR teaching_mode IS NULL);
SELECT id,course_id,start_date,enrolled_count FROM biz_course_schedule WHERE del_flag='0' AND start_time IS NULL;
SELECT config_key,content_json->>'$.workHours' AS legacy_hours FROM cms_intro_config
WHERE config_key='company_profile' AND content_json->'$.serviceHours' IS NULL;
