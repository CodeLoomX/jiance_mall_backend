-- 建策科技业务初始化脚本（新建空库在 01_系统初始化.sql、02_Quartz初始化.sql 后执行）
-- 本脚本会重建同名业务表并写入默认业务数据与业务菜单。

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
-- 默认种子数据（内容模块）
-- ----------------------------
INSERT INTO cms_banner (id, title, subtitle, badge_text, image_url, theme_style, jump_type, jump_target, sort_order, status, del_flag, create_by, create_time)
VALUES
(1, '建策科技 · 企业简介', '专注 ICT 认证培训与企业云产品服务', '新三板挂牌 · 830868', '/profile/banner/company.jpg', 'blue', 'company_intro', '', 1, '1', '0', 'admin', SYSDATE()),
(2, '南京工匠学院介绍', '工业和工程数字技能赋能 · 精品视频课程', '市总工会授牌 · 省级重点扶持', '/profile/banner/academy.jpg', 'red', 'craftsman_intro', '', 2, '1', '0', 'admin', SYSDATE()),
(3, 'H3C / 红帽认证线下实训班', '近期排期明确 · 全真机实验环境', '官方授权 · 线下真机', '/profile/banner/course.jpg', 'indigo', 'course_tab', '', 3, '1', '0', 'admin', SYSDATE()),
(4, '移动云电脑 · Token算力直供', '企业采购专享 · 一键在线询价', '政企直供 · 在线询价', '/profile/banner/product.jpg', 'teal', 'product_tab', '', 4, '1', '0', 'admin', SYSDATE());

INSERT INTO cms_intro_config (id, config_key, title, content_json, del_flag, create_by, create_time)
VALUES
(1, 'company_profile', '建策科技',
 JSON_OBJECT(
     'stockCode', '830868',
     'website', 'www.jiancenj.com',
     'hotline', '025-86208368',
     'wechat', 'jiance_edu01',
     'qrcodeUrl', '',
     'address', '南京市雨花台区软件大道180号建策实训中心',
     'workHours', '周一至周日 09:00 - 18:30',
     'summary', '专注 H3C、红帽认证线下培训，提供移动云电脑、Token 及 IT 产品服务。',
     'tags', JSON_ARRAY('新三板挂牌 · 830868', 'H3C授权培训中心', '红帽认证培训伙伴', '南京工匠学院共建单位')
 ),
 '0', 'admin', SYSDATE()),
(2, 'craftsman_academy', '南京工匠学院',
 JSON_OBJECT(
     'awardTitle', '南京市总工会授牌资质',
     'supportLevel', '江苏省重点扶持名额',
     'plannedCourseCount', 20,
     'storageQuotaGb', 20,
     'advantages', JSON_ARRAY('官方认证授牌基地，面向南京市工会职工技能提升', '入选江苏省重点扶持计划，持续开展高质量发展数字化实训', '支持站内高清视频点播，并兼容小鹅通与百度网盘课件直达', '依托建策科技真机实验室，支撑工会与企业定制化现场实训'),
     'directions', JSON_ARRAY('网络运维', 'Linux 系统', '云与 AI 赋能', '安全与实操'),
     'overview', '南京工匠学院由南京市总工会授牌认定，2026 年入选江苏省重点扶持名额。依托建策科技实训基地与师资体系，面向全市工会职工开展网络运维、Linux 系统、云计算与 AI 应用实战赋能。'
 ),
 '0', 'admin', SYSDATE());

INSERT INTO cms_notice (id, title, category, summary, content, is_top, publish_time, expire_time, status, del_flag, create_by, create_time)
VALUES
(1, '12 月 H3CNE / 红帽 RHCE 线下真机实训班火热招生中', 'class_open',
 '本期线下班配备全真机实验环境，支持小程序在线支付直接锁定席位，开班前由教务统一安排入群。',
 '各位学员：12 月 H3CNE / 红帽 RHCE 线下真机实训班现已全面开放报名。本期班期配备建策科技软件大道实训中心全真机实验环境，由原厂认证讲师全程面授带教，支持小程序在线选班期与微信支付锁定席位，开班前教务老师将第一时间联系确认排班并拉群通知。',
 1, SYSDATE(), '2026-12-31 23:59:59', '1', '0', 'admin', SYSDATE()),
(2, '南京工匠学院首批 6 门职工数字化赋能示范精品课正式上线', 'academy_news',
 '覆盖园区网故障排错、Linux 自动化运维、AI 办公提效与等保安全加固，支持小程序高清点播与外链学习。',
 '南京工匠学院首批 6 门面向全市工会职工的数字化赋能示范精品课程已正式上线，内容覆盖企业园区网故障排查与核心路由实战、Linux 生产环境日常巡检与自动化运维、AI 办公提效及内网安全加固等紧缺方向，欢迎前往「工匠学院」板块免费学习。',
 0, SYSDATE(), '2027-03-31 23:59:59', '1', '0', 'admin', SYSDATE()),
(3, '政企客户批量采购移动云电脑与 AI Token 资源包享年度折扣', 'platform',
 '支持对公结算、正规专票及 1 对 1 技术顾问方案核价，点击产品商城即可在线提交询价单。',
 '为助力政企客户降本增效，即日起批量采购移动云电脑政企版/进阶版及 AI Token 算力资源包均可享受年度阶梯折扣，支持对公结算与正规增值税专票，并由专属销售顾问提供 1 对 1 选型核价服务。',
 0, SYSDATE(), '2027-01-31 23:59:59', '1', '0', 'admin', SYSDATE());

-- ----------------------------
-- 业务菜单与权限 SQL（B 模块主键分段：2500 ~ 2999）
-- ----------------------------
DELETE FROM sys_menu WHERE menu_id BETWEEN 2500 AND 2525;

-- 一级目录：内容展示
INSERT INTO sys_menu VALUES (2500, '内容展示', 0, 3, 'content', NULL, '', '', 1, 0, 'M', '0', '0', '', 'documentation', 'admin', SYSDATE(), '', NULL, '小程序内容展示管理目录');

-- 二级菜单：滚动栏管理
INSERT INTO sys_menu VALUES (2501, '滚动栏管理', 2500, 1, 'banner', 'content/banner', '', '', 1, 0, 'C', '0', '0', 'business:content:banner:list', 'slider', 'admin', SYSDATE(), '', NULL, '首页滚动栏轮播管理');
INSERT INTO sys_menu VALUES (2502, '滚动栏查询', 2501, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:query', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2503, '滚动栏新增', 2501, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:add', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2504, '滚动栏修改', 2501, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2505, '滚动栏删除', 2501, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:remove', '#', 'admin', SYSDATE(), '', NULL, '');

-- 二级菜单：介绍管理
INSERT INTO sys_menu VALUES (2511, '介绍管理', 2500, 2, 'intro', 'content/intro', '', '', 1, 0, 'C', '0', '0', 'business:content:intro:query', 'edit', 'admin', SYSDATE(), '', NULL, '企业简介与工匠学院介绍配置');
INSERT INTO sys_menu VALUES (2512, '介绍修改', 2511, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:intro:edit', '#', 'admin', SYSDATE(), '', NULL, '');

-- 二级菜单：公告管理
INSERT INTO sys_menu VALUES (2521, '公告管理', 2500, 3, 'notice', 'content/notice', '', '', 1, 0, 'C', '0', '0', 'business:content:notice:list', 'message', 'admin', SYSDATE(), '', NULL, '面向小程序的公告管理');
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
    category          VARCHAR(30)   NOT NULL                COMMENT '体系分类（H3C / RedHat）',
    price_fen         INT           NOT NULL DEFAULT 0      COMMENT '课程学费（单位：分）',
    hours_desc        VARCHAR(60)   NOT NULL                COMMENT '课时安排（如：40课时（5天））',
    audience          VARCHAR(200)  DEFAULT ''              COMMENT '适合人群',
    delivery_desc     VARCHAR(100)  DEFAULT ''              COMMENT '授课方式（如：线下实训 · 近期开班）',
    cover_url         VARCHAR(500)  DEFAULT ''              COMMENT '课程封面图 URL',
    intro             TEXT                                  COMMENT '课程简介',
    is_home_recommend TINYINT(1)    NOT NULL DEFAULT 0      COMMENT '是否首页热门展示（1是 0否）',
    sort_order        INT           NOT NULL DEFAULT 10     COMMENT '排序号（越小越靠前）',
    status            CHAR(1)       NOT NULL DEFAULT '1'    COMMENT '上下架状态（1上架 0下架）',
    del_flag          CHAR(1)       NOT NULL DEFAULT '0'    COMMENT '逻辑删除标志（0正常 2删除）',
    create_by         VARCHAR(64)   DEFAULT ''              COMMENT '创建者',
    create_time       DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by         VARCHAR(64)   DEFAULT ''              COMMENT '更新者',
    update_time       DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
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
    enrolled_count INT           NOT NULL DEFAULT 0      COMMENT '已报名/已锁定人数',
    enroll_status  VARCHAR(20)   NOT NULL DEFAULT 'open' COMMENT '招生状态（open招生中 / nearly_full即将满班 / full已满班 / closed已截止）',
    version        INT           NOT NULL DEFAULT 0      COMMENT '乐观锁版本号（防高并发超卖）',
    del_flag       CHAR(1)       NOT NULL DEFAULT '0'    COMMENT '逻辑删除标志（0正常 2删除）',
    create_by      VARCHAR(64)   DEFAULT ''              COMMENT '创建者',
    create_time    DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by      VARCHAR(64)   DEFAULT ''              COMMENT '更新者',
    update_time    DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_schedule_course_date (del_flag, course_id, start_date),
    KEY idx_schedule_status (del_flag, enroll_status, start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='开班计划表';

-- ----------------------------
-- 默认种子数据（认证课程与开班计划）
-- ----------------------------
INSERT INTO biz_course (id, name, short_title, category, price_fen, hours_desc, audience, delivery_desc, cover_url, intro, is_home_recommend, sort_order, status, del_flag, create_by, create_time)
VALUES
(1, 'H3CNE 认证培训', 'H3CNE / H3CSE 认证班', 'H3C', 250000, '40课时（5天）', '网络运维与 IT 从业人员', '线下实训 · 近期开班', '', '系统讲解网络基础与路由交换核心技术，线下实训面授，真实机架实验环境，原厂认证讲师手把手带教。', 1, 1, '1', '0', 'admin', SYSDATE()),
(2, 'H3CSE 认证培训', 'H3CSE 高级路由交换班', 'H3C', 420000, '64课时（8天）', '具备网络基础的运维与集成工程师', '线下实训 · 周末精讲', '', '深入大中型企业网络路由交换、安全与高可用架构，真机实验实战，夯实中级认证技能。', 1, 2, '1', '0', 'admin', SYSDATE()),
(3, 'H3CPME 认证培训', 'H3CPME 项目管理认证', 'H3C', 680000, '48课时（6天）', 'IT 项目经理与售前交付骨干', '线下实训 · 近期开班', '', '聚焦网络工程项目管理与全周期交付规范，结合真实政企案例讲透交付流程与风险管控。', 0, 3, '1', '0', 'admin', SYSDATE()),
(4, 'H3C WLAN 无线认证', 'H3C WLAN 无线规划班', 'H3C', 680000, '40课时（5天）', '企业无线网络规划与运维工程师', '线下实训 · 近期开班', '', '覆盖 Wi-Fi 6/7 园区无线网络规划、AC+AP 漫游优化、射频调优与排错实战。', 0, 4, '1', '0', 'admin', SYSDATE()),
(5, 'H3CIE 认证培训', 'H3CIE 专家冲刺班', 'H3C', 1280000, '96课时（12天）', '资深网络架构师与高级技术专家', '线下实训 · 专家冲刺', '', '面向互联网专家级认证，提供全真 LAB 拓扑模拟、故障排错精讲与 1 对 1 考前辅导。', 0, 5, '1', '0', 'admin', SYSDATE()),
(6, '红帽 RHCE 认证培训', '红帽 RHCE / RHCSE 认证班', 'RedHat', 380000, '48课时（6天）', 'Linux 系统运维与云计算从业者', '线下实训 · 全日制脱产', '', '紧贴企业生产环境，系统掌握 RHEL 系统管理、Ansible 自动化运维与核心服务部署。', 1, 6, '1', '0', 'admin', SYSDATE()),
(7, '红帽 RHCSE 认证培训', '红帽 RHCSE 架构安全班', 'RedHat', 560000, '56课时（7天）', '具备 Linux 基础的系统架构与安全工程师', '线下实训 · 近期开班', '', '聚焦企业级 Linux 高级安全加固、容器平台与高可用集群运维实践。', 0, 7, '1', '0', 'admin', SYSDATE());

INSERT INTO biz_course_schedule (id, course_id, schedule_name, start_date, location, capacity, enrolled_count, enroll_status, version, del_flag, create_by, create_time)
VALUES
(1, 1, '近期线下班', '2026-12-18', '南京软件大道实训室 A', 20, 14, 'open', 0, '0', 'admin', SYSDATE()),
(2, 1, '下期预约班', '2027-01-12', '南京软件大道实训室 A', 20, 6, 'open', 0, '0', 'admin', SYSDATE()),
(3, 2, '12月周末精讲班', '2026-12-21', '南京软件大道实训室 B', 16, 13, 'nearly_full', 0, '0', 'admin', SYSDATE()),
(4, 5, 'H3CIE 专家冲刺班', '2026-12-26', '南京总部实验室 3F', 12, 9, 'nearly_full', 0, '0', 'admin', SYSDATE()),
(5, 6, 'RHCE 全日制脱产班', '2026-12-22', '南京软件大道 Linux 实验室', 18, 11, 'open', 0, '0', 'admin', SYSDATE());

-- ----------------------------
-- 业务菜单与权限 SQL（A 模块主键分段：2000 ~ 2499）
-- ----------------------------
DELETE FROM sys_menu WHERE menu_id IN (2000, 2011, 2012, 2013, 2014, 2015, 2021, 2022, 2023, 2024, 2025);

INSERT INTO sys_menu VALUES (2000, '业务运营', 0, 4, 'business', NULL, '', '', 1, 0, 'M', '0', '0', '', 'shopping', 'admin', SYSDATE(), '', NULL, '业务运营管理目录');

INSERT INTO sys_menu VALUES (2011, '认证课程', 2000, 2, 'course', 'course/index', '', '', 1, 0, 'C', '0', '0', 'business:course:list', 'education', 'admin', SYSDATE(), '', NULL, 'H3C/红帽认证课程管理');
INSERT INTO sys_menu VALUES (2012, '课程查询', 2011, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:query', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2013, '课程新增', 2011, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:add', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2014, '课程修改', 2011, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2015, '课程删除', 2011, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:remove', '#', 'admin', SYSDATE(), '', NULL, '');

INSERT INTO sys_menu VALUES (2021, '开班计划', 2000, 3, 'schedule', 'course/schedule', '', '', 1, 0, 'C', '0', '0', 'business:course:schedule:list', 'date', 'admin', SYSDATE(), '', NULL, '线下班期排期管理');
INSERT INTO sys_menu VALUES (2022, '班期查询', 2021, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:query', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2023, '班期新增', 2021, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:add', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2024, '班期修改', 2021, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT INTO sys_menu VALUES (2025, '班期删除', 2021, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:remove', '#', 'admin', SYSDATE(), '', NULL, '');
