SET NAMES utf8mb4;

-- 微信账号继续使用原有唯一键。线下档案没有登录身份，只有人工核实后才能归到微信账号。
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_member' AND column_name='openid' AND is_nullable='YES'),
 'SELECT 1','ALTER TABLE trade_member MODIFY appid VARCHAR(64) COLLATE utf8mb4_bin NULL, MODIFY openid VARCHAR(128) COLLATE utf8mb4_bin NULL');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_member' AND column_name='customer_source'),
 'SELECT 1','ALTER TABLE trade_member ADD COLUMN customer_source VARCHAR(12) NOT NULL DEFAULT ''wechat''');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_member' AND column_name='merged_into'),
 'SELECT 1','ALTER TABLE trade_member ADD COLUMN merged_into BIGINT NULL');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_member' AND column_name='offline_slot'),
 'SELECT 1','ALTER TABLE trade_member ADD COLUMN offline_slot TINYINT GENERATED ALWAYS AS (IF(customer_source=''offline'' AND del_flag=''0'',1,NULL)) VIRTUAL');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='trade_member' AND index_name='uk_offline_contact'),
 'SELECT 1','ALTER TABLE trade_member ADD UNIQUE KEY uk_offline_contact (phone,real_name,offline_slot)');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.table_constraints WHERE constraint_schema=DATABASE() AND table_name='trade_member' AND constraint_name='ck_customer_identity'),
 'SELECT 1','ALTER TABLE trade_member ADD CONSTRAINT ck_customer_identity CHECK ((customer_source=''wechat'' AND appid IS NOT NULL AND openid IS NOT NULL) OR (customer_source=''offline'' AND appid IS NULL AND openid IS NULL AND unionid IS NULL AND COALESCE(real_name,'''')<>'''' AND COALESCE(phone,'''')<>''''))');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_order' AND column_name='historical'),
 'SELECT 1','ALTER TABLE trade_order ADD COLUMN historical TINYINT NOT NULL DEFAULT 0');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_inquiry' AND column_name='reception_time'),
 'SELECT 1','ALTER TABLE trade_inquiry ADD COLUMN reception_time DATETIME NULL');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_inquiry' AND column_name='reception_address'),
 'SELECT 1','ALTER TABLE trade_inquiry ADD COLUMN reception_address VARCHAR(255) NULL');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_inquiry' AND column_name='reception_note'),
 'SELECT 1','ALTER TABLE trade_inquiry ADD COLUMN reception_note VARCHAR(300) NULL');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='trade_inquiry' AND column_name='visit_version'),
 'SELECT 1','ALTER TABLE trade_inquiry ADD COLUMN visit_version INT NOT NULL DEFAULT 0');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='trade_inquiry' AND index_name='idx_visit_date'),
 'SELECT 1','ALTER TABLE trade_inquiry ADD KEY idx_visit_date (kind,status,reception_time)');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

START TRANSACTION;
-- 保留旧记录的申请时间和跟进日志，已关闭的预约沿用原状态。
UPDATE trade_inquiry SET status='pending',update_time=update_time
WHERE kind='visit' AND status IN ('contacted','callback') AND reception_time IS NULL AND visit_version=0;

-- 仅收回删除日志的授权，不改变历史操作记录。
DELETE rm FROM sys_role_menu rm JOIN sys_menu m ON m.menu_id=rm.menu_id WHERE m.perms='monitor:operlog:remove';
DELETE FROM sys_menu WHERE perms='monitor:operlog:remove';
UPDATE sys_menu SET menu_name='客户管理' WHERE menu_id=2121 AND perms='business:customer:list' AND menu_name='小程序用户';
UPDATE sys_menu SET menu_name='维护客户资料' WHERE menu_id=2128 AND perms='business:customer:edit' AND menu_name='维护单位与标签';

INSERT INTO sys_menu SELECT 2111, '历史订单补录', 2101, 10, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:order:history', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2111 OR perms='business:order:history');
INSERT INTO sys_menu SELECT 2112, '办理到访预约', 2101, 11, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:order:visit', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2112 OR perms='business:order:visit');
INSERT INTO sys_menu SELECT 2113, '课程业务数据', 2101, 12, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:scope:course', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2113 OR perms='business:scope:course');
INSERT INTO sys_menu SELECT 2114, '商品业务数据', 2101, 13, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:scope:product', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2114 OR perms='business:scope:product');
INSERT INTO sys_menu SELECT 2115, '到访预约数据', 2101, 14, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:scope:visit', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2115 OR perms='business:scope:visit');
INSERT INTO sys_menu SELECT 2131, '新增线下客户', 2121, 9, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:customer:add', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2131 OR perms='business:customer:add');
INSERT INTO sys_menu SELECT 2132, '关联访客记录', 2121, 10, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:customer:link', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2132 OR perms='business:customer:link');
INSERT INTO sys_menu SELECT 2133, '合并至微信用户', 2121, 11, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:customer:merge', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2133 OR perms='business:customer:merge');

-- 只给本次新建的岗位分配初始权限。重复升级不会覆盖岗位调整，不绑定员工账号。
INSERT INTO sys_role (role_name,role_key,role_sort,data_scope,menu_check_strictly,status,del_flag,create_by,create_time)
SELECT '教务','jiance_education',10,'5',0,'0','0','admin',NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key='jiance_education' OR (role_name='教务' AND del_flag='0'));
SET @new_role=IF(ROW_COUNT()=1,LAST_INSERT_ID(),NULL);
INSERT INTO sys_role_menu (role_id,menu_id)
SELECT @new_role,menu_id FROM sys_menu WHERE @new_role IS NOT NULL AND menu_id IN (2000,2001,2011,2012,2021,2022,2023,2024,2026,2027,2100,2101,2102,2103,2104,2106,2107,2109,2110,2112,2113,2115,2121,2122,2123,2126,2128,2130,2131,2132);

INSERT INTO sys_role (role_name,role_key,role_sort,data_scope,menu_check_strictly,status,del_flag,create_by,create_time)
SELECT '产品销售','jiance_sales',11,'5',0,'0','0','admin',NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key='jiance_sales' OR (role_name='产品销售' AND del_flag='0'));
SET @new_role=IF(ROW_COUNT()=1,LAST_INSERT_ID(),NULL);
INSERT INTO sys_role_menu (role_id,menu_id)
SELECT @new_role,menu_id FROM sys_menu WHERE @new_role IS NOT NULL AND menu_id IN (2000,2031,2032,2100,2101,2102,2103,2104,2106,2107,2109,2110,2114,2121,2122,2123,2126,2128,2130,2131,2132);

INSERT INTO sys_role (role_name,role_key,role_sort,data_scope,menu_check_strictly,status,del_flag,create_by,create_time)
SELECT '业务只读','jiance_reader',12,'5',0,'0','0','admin',NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key='jiance_reader' OR (role_name='业务只读' AND del_flag='0'));
SET @new_role=IF(ROW_COUNT()=1,LAST_INSERT_ID(),NULL);
INSERT INTO sys_role_menu (role_id,menu_id)
SELECT @new_role,menu_id FROM sys_menu WHERE @new_role IS NOT NULL AND menu_id IN (2000,2011,2012,2021,2022,2031,2032,2100,2101,2102,2113,2114,2115,2121,2122,2130);
COMMIT;
