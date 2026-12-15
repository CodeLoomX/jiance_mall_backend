SET NAMES utf8mb4;
-- 无小程序账号的线下成交可单独登记。既有订单与班期人数保持不变。
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_member' AND column_name='company'),
 'SELECT 1','ALTER TABLE trade_member ADD COLUMN company VARCHAR(120) NOT NULL DEFAULT '''' AFTER gender');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_member' AND column_name='customer_tags'),
 'SELECT 1','ALTER TABLE trade_member ADD COLUMN customer_tags JSON AFTER company');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_order' AND column_name='member_id' AND is_nullable='YES'),
 'SELECT 1','ALTER TABLE trade_order MODIFY COLUMN member_id BIGINT NULL');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_order' AND column_name='source_inquiry_id'),
 'SELECT 1','ALTER TABLE trade_order ADD COLUMN source_inquiry_id BIGINT AFTER member_id');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='trade_order' AND index_name='uk_order_source'),
 'SELECT 1','ALTER TABLE trade_order ADD UNIQUE KEY uk_order_source(source_inquiry_id)');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='trade_order' AND index_name='idx_order_pay_time'),
 'SELECT 1','ALTER TABLE trade_order ADD KEY idx_order_pay_time(pay_time)');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='trade_inquiry' AND index_name='idx_inquiry_created'),
 'SELECT 1','ALTER TABLE trade_inquiry ADD KEY idx_inquiry_created(create_time)');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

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
