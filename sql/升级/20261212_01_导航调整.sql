-- 已有库导航升级。迁移 Swagger，并清理内置菜单及对应授权。
START TRANSACTION;

-- 已有接口权限的角色需要新父菜单，才能组成完整的导航树。
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT granted.role_id, monitoring.menu_id
FROM sys_role_menu granted
JOIN sys_menu swagger ON swagger.menu_id = granted.menu_id
JOIN sys_menu monitoring ON monitoring.menu_id = 2 AND monitoring.parent_id = 0
    AND monitoring.path = 'monitor' AND monitoring.menu_type = 'M'
LEFT JOIN sys_role_menu existing_parent ON existing_parent.role_id = granted.role_id
    AND existing_parent.menu_id = monitoring.menu_id
WHERE swagger.menu_id = 117 AND swagger.parent_id = 3 AND swagger.path = 'swagger'
    AND swagger.component = 'tool/swagger/index' AND existing_parent.role_id IS NULL;

UPDATE sys_menu swagger
JOIN sys_menu monitoring ON monitoring.menu_id = 2 AND monitoring.parent_id = 0
    AND monitoring.path = 'monitor' AND monitoring.menu_type = 'M'
SET swagger.parent_id = monitoring.menu_id,
    swagger.order_num = 7
WHERE swagger.menu_id = 117 AND swagger.parent_id = 3 AND swagger.path = 'swagger'
    AND swagger.component = 'tool/swagger/index';

DELETE removed_menu, removed_grant
FROM sys_menu removed_menu
LEFT JOIN sys_role_menu removed_grant ON removed_grant.menu_id = removed_menu.menu_id
LEFT JOIN sys_menu child ON child.parent_id = removed_menu.menu_id
WHERE removed_menu.menu_id = 4 AND removed_menu.parent_id = 0 AND removed_menu.is_frame = 0
    AND child.menu_id IS NULL
    AND TRIM(TRAILING '/' FROM removed_menu.path) IN (
        'http://ruoyi.vip', 'https://ruoyi.vip', 'http://www.ruoyi.vip', 'https://www.ruoyi.vip',
        'https://github.com/CodeLoomX/jiance_mall_web'
    );

DELETE removed_button, removed_grant
FROM sys_menu removed_button
JOIN sys_menu generator ON generator.menu_id = removed_button.parent_id
    AND generator.menu_id = 116 AND generator.parent_id = 3 AND generator.component = 'tool/gen/index'
LEFT JOIN sys_role_menu removed_grant ON removed_grant.menu_id = removed_button.menu_id
WHERE removed_button.menu_id BETWEEN 1055 AND 1060 AND removed_button.menu_type = 'F'
    AND removed_button.perms IN ('tool:gen:query', 'tool:gen:edit', 'tool:gen:remove',
        'tool:gen:import', 'tool:gen:preview', 'tool:gen:code');

DELETE removed_menu, removed_grant
FROM sys_menu removed_menu
LEFT JOIN sys_role_menu removed_grant ON removed_grant.menu_id = removed_menu.menu_id
LEFT JOIN sys_menu child ON child.parent_id = removed_menu.menu_id
WHERE removed_menu.parent_id = 3 AND removed_menu.menu_type = 'C' AND child.menu_id IS NULL
    AND ((removed_menu.menu_id = 115 AND removed_menu.component = 'tool/build/index')
        OR (removed_menu.menu_id = 116 AND removed_menu.component = 'tool/gen/index'));

-- 目录下存在自定义菜单时保留目录。
DELETE removed_menu, removed_grant
FROM sys_menu removed_menu
LEFT JOIN sys_role_menu removed_grant ON removed_grant.menu_id = removed_menu.menu_id
LEFT JOIN sys_menu child ON child.parent_id = removed_menu.menu_id
WHERE removed_menu.menu_id = 3 AND removed_menu.parent_id = 0 AND removed_menu.path = 'tool'
    AND removed_menu.menu_type = 'M' AND child.menu_id IS NULL;

COMMIT;
