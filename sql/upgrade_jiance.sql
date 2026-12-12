-- 在已有开发库上执行。按旧值匹配默认数据，可重复执行。
START TRANSACTION;

UPDATE sys_menu
SET menu_name = '项目源码',
    path = 'https://github.com/CodeLoomX/jiance_mall_web',
    remark = 'jiance Web 仓库'
WHERE menu_id = 4 AND menu_name = '若依官网' AND path = 'http://ruoyi.vip';

UPDATE sys_dept SET dept_name = '建策科技'
WHERE dept_id = 100 AND parent_id = 0 AND dept_name IN ('若依科技', 'jiance');

UPDATE sys_dept SET leader = '管理员'
WHERE dept_id BETWEEN 100 AND 109 AND leader = '若依' AND email = 'ry@qq.com';

UPDATE sys_user SET nick_name = '管理员'
WHERE user_id IN (1, 2) AND user_name IN ('admin', 'ry') AND nick_name = '若依';

UPDATE sys_notice
SET notice_title = '系统上线通知', notice_content = '管理后台已启用。'
WHERE notice_id = 1 AND (
    (notice_title = '温馨提醒：2018-07-01 若依新版本发布啦' AND notice_content = '新版本内容')
    OR (notice_title = 'jiance 上线通知' AND notice_content = 'jiance 管理后台已启用。')
);

UPDATE sys_notice
SET notice_title = '系统维护通知', notice_content = '维护时间以实际安排为准。'
WHERE notice_id = 2 AND (
    (notice_title = '维护通知：2018-07-01 若依系统凌晨维护' AND notice_content = '维护内容')
    OR (notice_title = 'jiance 系统维护通知' AND notice_content = '维护时间以实际安排为准。')
);

UPDATE sys_notice
SET notice_title = '系统介绍',
    notice_content = '<p>管理后台提供用户、角色、菜单及系统配置管理。</p>'
WHERE notice_id = 3 AND (
    (notice_title = '若依开源框架介绍' AND notice_content LIKE '%RuoYi开源项目%http://ruoyi.vip%')
    OR (notice_title = 'jiance 系统介绍' AND notice_content = '<p>jiance 管理后台提供用户、角色、菜单及系统配置管理。</p>')
);

-- 调用目标中的类名在括号前，保留任务参数原文。
UPDATE sys_job
SET invoke_target = CONCAT('com.jiance.', SUBSTRING(invoke_target, CHAR_LENGTH('com.ruoyi.') + 1))
WHERE invoke_target LIKE 'com.ruoyi.%';

UPDATE gen_table
SET package_name = CONCAT('com.jiance', SUBSTRING(package_name, CHAR_LENGTH('com.ruoyi') + 1))
WHERE package_name = 'com.ruoyi' OR package_name LIKE 'com.ruoyi.%';

COMMIT;
