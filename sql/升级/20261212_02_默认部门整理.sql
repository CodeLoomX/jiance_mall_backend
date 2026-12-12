-- 已有库部门升级。匹配未改动的预置部门，仅清理没有业务关联的样例数据。
DROP TEMPORARY TABLE IF EXISTS tmp_jiance_demo_departments;
CREATE TEMPORARY TABLE tmp_jiance_demo_departments (
    dept_id bigint NOT NULL PRIMARY KEY
);

START TRANSACTION;

SET @jiance_company_id = (
    SELECT dept_id FROM sys_dept
    WHERE dept_id = 100 AND parent_id = 0 AND ancestors = '0' AND del_flag = '0'
        AND dept_name IN ('若依科技', 'jiance', '建策科技')
);

INSERT INTO tmp_jiance_demo_departments (dept_id)
SELECT d.dept_id
FROM sys_dept d
JOIN (
    SELECT 101 AS dept_id, 100 AS parent_id, '0,100' AS ancestors, '深圳总公司' AS dept_name, 1 AS order_num
    UNION ALL SELECT 102, 100, '0,100', '长沙分公司', 2
    UNION ALL SELECT 103, 101, '0,100,101', '研发部门', 1
    UNION ALL SELECT 104, 101, '0,100,101', '市场部门', 2
    UNION ALL SELECT 105, 101, '0,100,101', '测试部门', 3
    UNION ALL SELECT 106, 101, '0,100,101', '财务部门', 4
    UNION ALL SELECT 107, 101, '0,100,101', '运维部门', 5
    UNION ALL SELECT 108, 102, '0,100,102', '市场部门', 1
    UNION ALL SELECT 109, 102, '0,100,102', '财务部门', 2
) seed ON d.dept_id = seed.dept_id AND d.parent_id = seed.parent_id AND d.ancestors = seed.ancestors
    AND d.dept_name = seed.dept_name AND d.order_num = seed.order_num
WHERE @jiance_company_id IS NOT NULL AND d.create_by = 'admin'
    AND COALESCE(d.update_by, '') = '' AND d.update_time IS NULL
    AND d.status = '0' AND d.del_flag = '0'
    AND d.leader IN ('若依', '管理员') AND d.phone = '15888888888' AND d.email = 'ry@qq.com';

UPDATE sys_dept
SET dept_name = '建策科技'
WHERE dept_id = @jiance_company_id AND dept_name <> '建策科技';

UPDATE sys_dept
SET leader = NULL, phone = NULL, email = NULL
WHERE dept_id = @jiance_company_id
    AND leader IN ('若依', '管理员') AND phone = '15888888888' AND email = 'ry@qq.com';

-- 原 101 树包含自定义部门、实际用户或自定义授权时，保留原部门名称。
SET @jiance_demo_branch_in_use = EXISTS (
    SELECT 1
    FROM sys_dept d
    LEFT JOIN tmp_jiance_demo_departments seed ON seed.dept_id = d.dept_id
    LEFT JOIN sys_user u ON u.dept_id = d.dept_id
    LEFT JOIN sys_role_dept rd ON rd.dept_id = d.dept_id
    WHERE (d.dept_id = 101 OR FIND_IN_SET('101', d.ancestors) > 0)
        AND ((d.dept_id <> 101 AND seed.dept_id IS NULL)
            OR (u.user_id IS NOT NULL AND NOT (
                (u.user_id = 1 AND u.user_name = 'admin' AND d.dept_id = 103)
                OR (u.user_id = 2 AND u.user_name = 'ry' AND d.dept_id = 105)
            ))
            OR (rd.role_id IS NOT NULL AND NOT (rd.role_id = 2 AND d.dept_id IN (101, 105))))
);

UPDATE sys_dept d
JOIN tmp_jiance_demo_departments seed ON seed.dept_id = d.dept_id
LEFT JOIN sys_dept management ON management.parent_id = @jiance_company_id
    AND management.dept_name = '管理部门' AND management.del_flag = '0'
SET d.dept_name = '管理部门', d.leader = NULL, d.phone = NULL, d.email = NULL
WHERE d.dept_id = 101 AND @jiance_demo_branch_in_use = 0 AND management.dept_id IS NULL;

INSERT INTO sys_dept (parent_id, ancestors, dept_name, order_num, create_by, create_time)
SELECT company.dept_id, CONCAT(company.ancestors, ',', company.dept_id), '管理部门', 1, 'admin', sysdate()
FROM sys_dept company
LEFT JOIN sys_dept management ON management.parent_id = company.dept_id
    AND management.dept_name = '管理部门' AND management.del_flag = '0'
WHERE company.dept_id = @jiance_company_id AND management.dept_id IS NULL;

SET @jiance_management_id = (
    SELECT dept_id FROM sys_dept
    WHERE parent_id = @jiance_company_id AND dept_name = '管理部门' AND status = '0' AND del_flag = '0'
    ORDER BY dept_id = 101 DESC, dept_id LIMIT 1
);

-- 移动默认账号。普通账号仅迁入已授权给其默认角色的部门。
UPDATE sys_user u
JOIN tmp_jiance_demo_departments seed ON seed.dept_id = u.dept_id
LEFT JOIN sys_user_role account_role ON account_role.user_id = u.user_id AND account_role.role_id = 2
LEFT JOIN sys_role_dept management_scope ON management_scope.role_id = account_role.role_id
    AND management_scope.dept_id = @jiance_management_id
SET u.dept_id = @jiance_management_id
WHERE @jiance_management_id IS NOT NULL
    AND ((u.user_id = 1 AND u.user_name = 'admin' AND seed.dept_id = 103)
        OR (u.user_id = 2 AND u.user_name = 'ry' AND seed.dept_id = 105 AND management_scope.role_id IS NOT NULL));

-- 普通角色的原始测试部门授权只有在样例部门已空置时才清理。
DELETE old_scope
FROM sys_role_dept old_scope
JOIN tmp_jiance_demo_departments seed ON seed.dept_id = old_scope.dept_id
JOIN sys_role default_role ON default_role.role_id = old_scope.role_id
    AND default_role.role_key = 'common' AND default_role.role_name = '普通角色' AND default_role.data_scope = '2'
JOIN sys_role_dept management_scope ON management_scope.role_id = old_scope.role_id
    AND management_scope.dept_id = @jiance_management_id
LEFT JOIN sys_role_dept extra_scope ON extra_scope.role_id = old_scope.role_id
    AND extra_scope.dept_id NOT IN (100, 101, 105)
LEFT JOIN sys_user member ON member.dept_id = old_scope.dept_id
LEFT JOIN sys_dept child ON child.parent_id = old_scope.dept_id
WHERE old_scope.role_id = 2 AND old_scope.dept_id = 105
    AND extra_scope.dept_id IS NULL AND member.user_id IS NULL AND child.dept_id IS NULL;

-- 先清理末级样例，再清理已空置的样例分支。
DELETE d FROM sys_dept d
JOIN tmp_jiance_demo_departments seed ON seed.dept_id = d.dept_id
LEFT JOIN sys_dept child ON child.parent_id = d.dept_id
LEFT JOIN sys_user member ON member.dept_id = d.dept_id
LEFT JOIN sys_role_dept role_scope ON role_scope.dept_id = d.dept_id
WHERE @jiance_management_id IS NOT NULL AND d.dept_id BETWEEN 103 AND 109
    AND child.dept_id IS NULL AND member.user_id IS NULL AND role_scope.role_id IS NULL;

DELETE d FROM sys_dept d
JOIN tmp_jiance_demo_departments seed ON seed.dept_id = d.dept_id
LEFT JOIN sys_dept child ON child.parent_id = d.dept_id
LEFT JOIN sys_user member ON member.dept_id = d.dept_id
LEFT JOIN sys_role_dept role_scope ON role_scope.dept_id = d.dept_id
WHERE @jiance_management_id IS NOT NULL AND d.dept_id IN (101, 102) AND d.dept_id <> @jiance_management_id
    AND child.dept_id IS NULL AND member.user_id IS NULL AND role_scope.role_id IS NULL;

COMMIT;
DROP TEMPORARY TABLE tmp_jiance_demo_departments;
