-- 首次保存写入 cms_intro_config 的 miniapp_tabbar，未保存时三个入口默认显示。
SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, create_by, create_time)
SELECT IF(EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2551), NULL, 2551),
       '底部导航', 2500, 7, 'tabbar', 'content/tabbar', 'C', 'business:content:tabbar:query', 'tab', 'admin', NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'business:content:tabbar:query' OR (parent_id = 2500 AND path = 'tabbar'));

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, menu_type, perms, icon, create_by, create_time)
SELECT IF(EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2552), NULL, 2552),
       '底部导航修改', menu_id, 1, '', 'F', 'business:content:tabbar:edit', '#', 'admin', NOW()
FROM sys_menu
WHERE perms = 'business:content:tabbar:query' AND component = 'content/tabbar'
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'business:content:tabbar:edit');

COMMIT;
