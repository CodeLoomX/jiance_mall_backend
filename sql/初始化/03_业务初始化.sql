-- 建策科技业务初始化脚本（新建空库在 01_系统初始化.sql、02_Quartz初始化.sql 后执行）
-- 重建同名业务表，仅预置认证类别与菜单。空白演示库可另执行 sql/演示/一期示例.sql。

SET NAMES utf8mb4;

-- ----------------------------
-- 1. 首页轮播表 cms_banner
-- ----------------------------
DROP TABLE IF EXISTS cms_banner;
CREATE TABLE cms_banner (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    title        VARCHAR(100)  NOT NULL                COMMENT '轮播主标题',
    subtitle     VARCHAR(200)  DEFAULT ''              COMMENT '副标题文案',
    badge_text   VARCHAR(60)   DEFAULT ''              COMMENT '角标文案',
    image_url    VARCHAR(500)  NOT NULL                COMMENT '封面图片 URL',
    theme_style  VARCHAR(30)   DEFAULT 'blue'          COMMENT '样式主题标识',
    jump_type    VARCHAR(30)   NOT NULL                COMMENT '跳转类型（company_intro/craftsman_intro/course_tab/product_tab/course_detail/product_detail/custom）',
    jump_target  VARCHAR(255)  DEFAULT ''              COMMENT '目标 ID 或自定义小程序路径',
    sort_order   INT           NOT NULL DEFAULT 1      COMMENT '排序号（越小越靠前）',
    status       CHAR(1)       NOT NULL DEFAULT '1'    COMMENT '状态（1启用 0停用）',
    del_flag     CHAR(1)       NOT NULL DEFAULT '0'    COMMENT '逻辑删除标志（0正常 2删除）',
    create_by    VARCHAR(64)   DEFAULT ''              COMMENT '创建者',
    create_time  DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by    VARCHAR(64)   DEFAULT ''              COMMENT '更新者',
    update_time  DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_cms_banner_status_sort (del_flag, status, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='首页轮播表';

-- ----------------------------
-- 2. 站点与学院介绍配置表 cms_intro_config
-- ----------------------------
DROP TABLE IF EXISTS cms_intro_config;
CREATE TABLE cms_intro_config (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    config_key   VARCHAR(50)   NOT NULL                COMMENT '唯一键（company_profile / craftsman_academy）',
    title        VARCHAR(100)  NOT NULL                COMMENT '主名称',
    content_json JSON          NOT NULL                COMMENT '结构化配置内容',
    del_flag     CHAR(1)       NOT NULL DEFAULT '0'    COMMENT '逻辑删除标志（0正常 2删除）',
    create_by    VARCHAR(64)   DEFAULT ''              COMMENT '创建者',
    create_time  DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by    VARCHAR(64)   DEFAULT ''              COMMENT '更新者',
    update_time  DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_cms_intro_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='企业与学院介绍配置表';

-- ----------------------------
-- 3. 面向小程序的公告管理表 cms_notice
-- ----------------------------
DROP TABLE IF EXISTS cms_notice_category;
CREATE TABLE cms_notice_category (
    code        VARCHAR(30)  NOT NULL                  COMMENT '分类固定编码',
    name        VARCHAR(40)  NOT NULL                  COMMENT '分类名称',
    sort_order  INT          NOT NULL DEFAULT 1        COMMENT '展示顺序（从 1 起连续递增）',
    status      CHAR(1)      NOT NULL DEFAULT '1'      COMMENT '状态（1启用 0停用）',
    del_flag    CHAR(1)      NOT NULL DEFAULT '0'      COMMENT '逻辑删除标志（0正常 2删除）',
    create_by   VARCHAR(64)  DEFAULT ''                COMMENT '创建者',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by   VARCHAR(64)  DEFAULT ''                COMMENT '更新者',
    update_time DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (code),
    KEY idx_cms_notice_category_sort (del_flag, status, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='小程序公告分类表';

INSERT INTO cms_notice_category (code, name, sort_order, status, del_flag, create_by)
VALUES
    ('class_open', '开班通知', 1, '1', '0', 'admin'),
    ('academy_news', '学院动态', 2, '1', '0', 'admin'),
    ('platform', '平台公告', 3, '1', '0', 'admin');

DROP TABLE IF EXISTS cms_notice;
CREATE TABLE cms_notice (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    title        VARCHAR(150)  NOT NULL                COMMENT '公告标题',
    category     VARCHAR(30)   NOT NULL                COMMENT '分类（class_open开班通知 / academy_news学院动态 / platform平台公告）',
    summary      VARCHAR(300)  DEFAULT ''              COMMENT '列表摘要',
    content      TEXT          NOT NULL                COMMENT '公告正文',
    is_top       TINYINT(1)    NOT NULL DEFAULT 0      COMMENT '是否置顶（1是 0否）',
    publish_time DATETIME      DEFAULT NULL            COMMENT '发布时间',
    expire_time  DATETIME      DEFAULT NULL            COMMENT '有效期截止时间（为空长期有效）',
    status       CHAR(1)       NOT NULL DEFAULT '0'    COMMENT '状态（0草稿/已撤回 1已发布）',
    del_flag     CHAR(1)       NOT NULL DEFAULT '0'    COMMENT '逻辑删除标志（0正常 2删除）',
    create_by    VARCHAR(64)   DEFAULT ''              COMMENT '创建者',
    create_time  DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by    VARCHAR(64)   DEFAULT ''              COMMENT '更新者',
    update_time  DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_cms_notice_active (del_flag, status, is_top, publish_time),
    KEY idx_cms_notice_category (del_flag, category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='小程序公告表';

-- ----------------------------
-- 业务菜单与权限 SQL（B 模块主键分段：2500 ~ 2999）
-- ----------------------------
DELETE FROM sys_menu WHERE menu_id BETWEEN 2500 AND 2525;

-- 一级目录：内容展示
INSERT INTO sys_menu VALUES (2500, '内容展示', 0, 1, 'content', NULL, '', '', 1, 0, 'M', '0', '0', '', 'documentation', 'admin', SYSDATE(), '', NULL, '小程序内容展示管理目录');

-- 二级菜单：滚动栏管理
INSERT INTO sys_menu VALUES (2501, '滚动栏管理', 2500, 1, 'banner', 'content/banner', '', '', 1, 0, 'C', '0', '0', 'business:content:banner:list', 'slider', 'admin', SYSDATE(), '', NULL, '首页滚动栏轮播管理');
INSERT INTO sys_menu VALUES (2502, '滚动栏查询', 2501, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:query', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2503, '滚动栏新增', 2501, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:add', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2504, '滚动栏修改', 2501, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2505, '滚动栏删除', 2501, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:remove', '#', 'admin', SYSDATE(), '', NULL, '');

-- 二级菜单：介绍管理
INSERT INTO sys_menu VALUES (2511, '公司介绍', 2500, 2, 'intro', 'content/intro', '', '', 1, 0, 'C', '0', '0', 'business:content:intro:query', 'build', 'admin', SYSDATE(), '', NULL, '公司介绍及联系方式');
INSERT INTO sys_menu VALUES (2512, '公司介绍修改', 2511, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:intro:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2513,'学院介绍',2500,3,'academy','content/academy','','',1,0,'C','0','0','business:content:academy:query','education','admin',SYSDATE(),'',NULL,'');
INSERT INTO sys_menu VALUES (2514,'学院介绍修改',2513,1,'',NULL,'','',1,0,'F','0','0','business:content:academy:edit','#','admin',SYSDATE(),'',NULL,'');
UPDATE sys_menu SET order_num=3 WHERE menu_id=1 AND path='system';
UPDATE sys_menu SET order_num=4 WHERE menu_id=2 AND path='monitor';

-- 二级菜单：公告管理
INSERT INTO sys_menu VALUES (2521, '公告管理', 2500, 4, 'notice', 'content/notice', '', 'ContentNotice', 1, 0, 'C', '0', '0', 'business:content:notice:list', 'message', 'admin', SYSDATE(), '', NULL, '面向小程序的公告管理');
INSERT INTO sys_menu VALUES (2522, '公告查询', 2521, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:notice:query', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2523, '公告新增', 2521, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:notice:add', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2524, '公告修改', 2521, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:notice:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2525, '公告删除', 2521, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:notice:remove', '#', 'admin', SYSDATE(), '', NULL, '');


-- ----------------------------
-- 4. 认证课程表 biz_course（A 模块）
-- ----------------------------
DROP TABLE IF EXISTS biz_course;
CREATE TABLE biz_course (
    id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    name              VARCHAR(120)  NOT NULL                COMMENT '课程名称（如：H3CNE 认证培训）',
    short_title       VARCHAR(120)  DEFAULT ''              COMMENT '首页短标题',
    category          VARCHAR(30)   NOT NULL                COMMENT '认证类别编码',
    online_pay_enabled TINYINT NOT NULL DEFAULT 1,
    version INT NOT NULL DEFAULT 0,
    sale_version INT NOT NULL DEFAULT 1,
    price_fen         INT           NOT NULL DEFAULT 0      COMMENT '课程学费（单位：分）',
    hours_desc        VARCHAR(60)   NOT NULL                COMMENT '课时安排（如：40课时（5天））',
    audience          VARCHAR(200)  DEFAULT ''              COMMENT '适合人群',
    delivery_desc     VARCHAR(100)  DEFAULT ''              COMMENT '班型补充说明',
    cover_url         VARCHAR(500)  DEFAULT ''              COMMENT '课程封面图 URL',
    intro             TEXT                                  COMMENT '课程简介',
    is_home_recommend TINYINT(1)    NOT NULL DEFAULT 0      COMMENT '是否首页热门展示（1是 0否）',
    sort_order        INT           NOT NULL DEFAULT 10     COMMENT '排序号（越小越靠前）',
    status            CHAR(1)       NOT NULL DEFAULT '0'    COMMENT '上下架状态（1上架 0下架）',
    del_flag          CHAR(1)       NOT NULL DEFAULT '0'    COMMENT '逻辑删除标志（0正常 2删除）',
    create_by         VARCHAR(64)   DEFAULT ''              COMMENT '创建者',
    create_time       DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by         VARCHAR(64)   DEFAULT ''              COMMENT '更新者',
    update_time       DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    total_hours INT NULL,
    training_days INT NULL,
    teaching_mode VARCHAR(20) NULL,
    class_type VARCHAR(60) NULL,
    PRIMARY KEY (id),
    KEY idx_biz_course_cat_status (del_flag, status, category, sort_order),
    KEY idx_biz_course_home (del_flag, status, is_home_recommend, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='认证课程表';

-- ----------------------------
-- 5. 开班计划表 biz_course_schedule（A 模块）
-- ----------------------------
DROP TABLE IF EXISTS biz_course_schedule;
CREATE TABLE biz_course_schedule (
    id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    course_id      BIGINT        NOT NULL                COMMENT '关联 biz_course.id',
    schedule_name  VARCHAR(100)  NOT NULL                COMMENT '班期名称（如：近期线下班 / 12月周末精讲班）',
    start_date     DATE          NOT NULL                COMMENT '开班日期',
    location       VARCHAR(150)  NOT NULL                COMMENT '实训室地点',
    capacity       INT           NOT NULL DEFAULT 20     COMMENT '计划招生限额',
    mock_count INT NOT NULL DEFAULT 0,
    sale_version INT NOT NULL DEFAULT 1,
    enrolled_count INT           NOT NULL DEFAULT 0      COMMENT '已报名/已锁定人数',
    enroll_status  VARCHAR(20)   NOT NULL DEFAULT 'closed' COMMENT '招生状态（open招生中 / nearly_full即将满班 / full已满班 / closed已截止）',
    version        INT           NOT NULL DEFAULT 0      COMMENT '乐观锁版本号（防高并发超卖）',
    del_flag       CHAR(1)       NOT NULL DEFAULT '0'    COMMENT '逻辑删除标志（0正常 2删除）',
    create_by      VARCHAR(64)   DEFAULT ''              COMMENT '创建者',
    create_time    DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by      VARCHAR(64)   DEFAULT ''              COMMENT '更新者',
    update_time    DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    start_time TIME NULL,
    deadline DATETIME NULL,
    enrollment_open TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_schedule_course_date (del_flag, course_id, start_date),
    KEY idx_schedule_status (del_flag, enroll_status, start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='开班计划表';

-- ----------------------------
-- 业务菜单与权限 SQL（A 模块主键分段：2000 ~ 2499）
-- ----------------------------
DELETE FROM sys_menu WHERE menu_id IN (2000, 2011, 2012, 2013, 2014, 2015, 2021, 2022, 2023, 2024, 2025);

INSERT INTO sys_menu VALUES (2000, '业务运营', 0, 2, 'business', NULL, '', '', 1, 0, 'M', '0', '0', '', 'shopping', 'admin', SYSDATE(), '', NULL, '业务运营管理目录');

INSERT INTO sys_menu VALUES (2011, '认证课程管理', 2000, 2, 'course', 'course/index', '', '', 1, 0, 'C', '0', '0', 'business:course:list', 'education', 'admin', SYSDATE(), '', NULL, '认证课程管理');
INSERT INTO sys_menu VALUES (2012, '课程查询', 2011, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:query', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2013, '课程新增', 2011, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:add', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2014, '课程修改', 2011, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2015, '课程删除', 2011, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:remove', '#', 'admin', SYSDATE(), '', NULL, '');

INSERT INTO sys_menu VALUES (2021, '开班计划', 2000, 3, 'schedule', 'course/schedule', '', '', 1, 0, 'C', '0', '0', 'business:course:schedule:list', 'date', 'admin', SYSDATE(), '', NULL, '线下班期排期管理');
INSERT INTO sys_menu VALUES (2022, '班期查询', 2021, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:query', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2023, '班期新增', 2021, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:add', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2024, '班期修改', 2021, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2025, '班期删除', 2021, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:remove', '#', 'admin', SYSDATE(), '', NULL, '');

DROP TABLE IF EXISTS biz_course_category;
DROP TABLE IF EXISTS biz_schedule_history;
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

INSERT INTO sys_menu SELECT 2001, '认证类别管理', 2000, 1, 'category', 'course/category', '', '', 1, 0, 'C', '0', '0', 'business:course:category:list', 'component', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2001);
INSERT INTO sys_menu SELECT 2002, '新增类别', 2001, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:category:add', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2002);
INSERT INTO sys_menu SELECT 2003, '修改类别', 2001, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:category:edit', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2003);
INSERT INTO sys_menu SELECT 2004, '删除类别', 2001, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:category:remove', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2004);
INSERT INTO sys_menu SELECT 2026, '查看学员名单', 2021, 6, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:students', '#', 'admin', SYSDATE(), '', NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2026);
