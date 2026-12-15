-- 保留公司原路由和授权，仅首次拆分时继承学院权限。
START TRANSACTION;
UPDATE sys_menu SET order_num=1 WHERE menu_id=2500 AND path='content';
UPDATE sys_menu SET order_num=2 WHERE menu_id=2000 AND path='business';
UPDATE sys_menu SET order_num=3 WHERE menu_id=1 AND path='system';
UPDATE sys_menu SET order_num=4 WHERE menu_id=2 AND path='monitor';
UPDATE sys_menu SET menu_name='认证类别管理',icon='component' WHERE menu_id=2001 AND component='course/category';
UPDATE sys_menu SET menu_name='认证课程管理',remark='认证课程管理' WHERE menu_id=2011 AND component='course/index';
UPDATE sys_menu SET menu_name='公司介绍',icon='build',remark='公司介绍及联系方式' WHERE menu_id=2511 AND component='content/intro';
UPDATE sys_menu SET menu_name='公司介绍修改' WHERE menu_id=2512 AND parent_id=2511;
UPDATE sys_menu SET order_num=4,route_name='ContentNotice' WHERE menu_id=2521 AND component='content/notice';
INSERT INTO sys_menu SELECT 2513,'学院介绍',2500,3,'academy','content/academy','','',1,0,'C','0','0','business:content:academy:query','education','admin',SYSDATE(),'',NULL,''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2513);
SET @academy_added=ROW_COUNT();
INSERT INTO sys_menu SELECT 2514,'学院介绍修改',2513,1,'',NULL,'','',1,0,'F','0','0','business:content:academy:edit','#','admin',SYSDATE(),'',NULL,''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2514);
SET @academy_edit_added=ROW_COUNT();
INSERT INTO sys_role_menu(role_id,menu_id)
SELECT src.role_id,src.menu_id+2 FROM sys_role_menu src
LEFT JOIN sys_role_menu dest ON dest.role_id=src.role_id AND dest.menu_id=src.menu_id+2
WHERE dest.menu_id IS NULL AND ((src.menu_id=2511 AND @academy_added=1) OR (src.menu_id=2512 AND @academy_edit_added=1));
COMMIT;
