-- 已有库升级脚本（可重复执行）：新增认证课程与开班计划表结构、种子数据与菜单权限（A 模块分段 2000 ~ 2025）
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS biz_course (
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

CREATE TABLE IF NOT EXISTS biz_course_schedule (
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

START TRANSACTION;

-- 7 门认证课程默认种子数据（对齐方案 PDF 第 10 页，学费统一以分存储）
INSERT INTO biz_course (id, name, short_title, category, price_fen, hours_desc, audience, delivery_desc, cover_url, intro, is_home_recommend, sort_order, status, del_flag, create_by, create_time)
SELECT 1, 'H3CNE 认证培训', 'H3CNE / H3CSE 认证班', 'H3C', 250000, '40课时（5天）', '网络运维与 IT 从业人员', '线下实训 · 近期开班', '', '系统讲解网络基础与路由交换核心技术，线下实训面授，真实机架实验环境，原厂认证讲师手把手带教。', 1, 1, '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course WHERE id = 1);

INSERT INTO biz_course (id, name, short_title, category, price_fen, hours_desc, audience, delivery_desc, cover_url, intro, is_home_recommend, sort_order, status, del_flag, create_by, create_time)
SELECT 2, 'H3CSE 认证培训', 'H3CSE 高级路由交换班', 'H3C', 420000, '64课时（8天）', '具备网络基础的运维与集成工程师', '线下实训 · 周末精讲', '', '深入大中型企业网络路由交换、安全与高可用架构，真机实验实战，夯实中级认证技能。', 1, 2, '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course WHERE id = 2);

INSERT INTO biz_course (id, name, short_title, category, price_fen, hours_desc, audience, delivery_desc, cover_url, intro, is_home_recommend, sort_order, status, del_flag, create_by, create_time)
SELECT 3, 'H3CPME 认证培训', 'H3CPME 项目管理认证', 'H3C', 680000, '48课时（6天）', 'IT 项目经理与售前交付骨干', '线下实训 · 近期开班', '', '聚焦网络工程项目管理与全周期交付规范，结合真实政企案例讲透交付流程与风险管控。', 0, 3, '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course WHERE id = 3);

INSERT INTO biz_course (id, name, short_title, category, price_fen, hours_desc, audience, delivery_desc, cover_url, intro, is_home_recommend, sort_order, status, del_flag, create_by, create_time)
SELECT 4, 'H3C WLAN 无线认证', 'H3C WLAN 无线规划班', 'H3C', 680000, '40课时（5天）', '企业无线网络规划与运维工程师', '线下实训 · 近期开班', '', '覆盖 Wi-Fi 6/7 园区无线网络规划、AC+AP 漫游优化、射频调优与排错实战。', 0, 4, '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course WHERE id = 4);

INSERT INTO biz_course (id, name, short_title, category, price_fen, hours_desc, audience, delivery_desc, cover_url, intro, is_home_recommend, sort_order, status, del_flag, create_by, create_time)
SELECT 5, 'H3CIE 认证培训', 'H3CIE 专家冲刺班', 'H3C', 1280000, '96课时（12天）', '资深网络架构师与高级技术专家', '线下实训 · 专家冲刺', '', '面向互联网专家级认证，提供全真 LAB 拓扑模拟、故障排错精讲与 1 对 1 考前辅导。', 0, 5, '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course WHERE id = 5);

INSERT INTO biz_course (id, name, short_title, category, price_fen, hours_desc, audience, delivery_desc, cover_url, intro, is_home_recommend, sort_order, status, del_flag, create_by, create_time)
SELECT 6, '红帽 RHCE 认证培训', '红帽 RHCE / RHCSE 认证班', 'RedHat', 380000, '48课时（6天）', 'Linux 系统运维与云计算从业者', '线下实训 · 全日制脱产', '', '紧贴企业生产环境，系统掌握 RHEL 系统管理、Ansible 自动化运维与核心服务部署。', 1, 6, '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course WHERE id = 6);

INSERT INTO biz_course (id, name, short_title, category, price_fen, hours_desc, audience, delivery_desc, cover_url, intro, is_home_recommend, sort_order, status, del_flag, create_by, create_time)
SELECT 7, '红帽 RHCSE 认证培训', '红帽 RHCSE 架构安全班', 'RedHat', 560000, '56课时（7天）', '具备 Linux 基础的系统架构与安全工程师', '线下实训 · 近期开班', '', '聚焦企业级 Linux 高级安全加固、容器平台与高可用集群运维实践。', 0, 7, '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course WHERE id = 7);

-- 5 个线下开班计划默认种子数据（对齐方案 PDF 第 11 页）
INSERT INTO biz_course_schedule (id, course_id, schedule_name, start_date, location, capacity, enrolled_count, enroll_status, version, del_flag, create_by, create_time)
SELECT 1, 1, '近期线下班', '2026-12-18', '南京软件大道实训室 A', 20, 14, 'open', 0, '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course_schedule WHERE id = 1);

INSERT INTO biz_course_schedule (id, course_id, schedule_name, start_date, location, capacity, enrolled_count, enroll_status, version, del_flag, create_by, create_time)
SELECT 2, 1, '下期预约班', '2027-01-12', '南京软件大道实训室 A', 20, 6, 'open', 0, '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course_schedule WHERE id = 2);

INSERT INTO biz_course_schedule (id, course_id, schedule_name, start_date, location, capacity, enrolled_count, enroll_status, version, del_flag, create_by, create_time)
SELECT 3, 2, '12月周末精讲班', '2026-12-21', '南京软件大道实训室 B', 16, 13, 'nearly_full', 0, '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course_schedule WHERE id = 3);

INSERT INTO biz_course_schedule (id, course_id, schedule_name, start_date, location, capacity, enrolled_count, enroll_status, version, del_flag, create_by, create_time)
SELECT 4, 5, 'H3CIE 专家冲刺班', '2026-12-26', '南京总部实验室 3F', 12, 9, 'nearly_full', 0, '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course_schedule WHERE id = 4);

INSERT INTO biz_course_schedule (id, course_id, schedule_name, start_date, location, capacity, enrolled_count, enroll_status, version, del_flag, create_by, create_time)
SELECT 5, 6, 'RHCE 全日制脱产班', '2026-12-22', '南京软件大道 Linux 实验室', 18, 11, 'open', 0, '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM biz_course_schedule WHERE id = 5);

-- 幂等写入「业务运营」目录及认证课程 / 开班计划菜单与按钮权限（A 模块分段 2000 ~ 2025）
INSERT IGNORE INTO sys_menu VALUES (2000, '业务运营', 0, 4, 'business', NULL, '', '', 1, 0, 'M', '0', '0', '', 'shopping', 'admin', SYSDATE(), '', NULL, '业务运营管理目录');

INSERT IGNORE INTO sys_menu VALUES (2011, '认证课程', 2000, 2, 'course', 'course/index', '', '', 1, 0, 'C', '0', '0', 'business:course:list', 'education', 'admin', SYSDATE(), '', NULL, 'H3C/红帽认证课程管理');
INSERT IGNORE INTO sys_menu VALUES (2012, '课程查询', 2011, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:query', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2013, '课程新增', 2011, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:add', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2014, '课程修改', 2011, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2015, '课程删除', 2011, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:remove', '#', 'admin', SYSDATE(), '', NULL, '');

INSERT IGNORE INTO sys_menu VALUES (2021, '开班计划', 2000, 3, 'schedule', 'course/schedule', '', '', 1, 0, 'C', '0', '0', 'business:course:schedule:list', 'date', 'admin', SYSDATE(), '', NULL, '线下班期排期管理');
INSERT IGNORE INTO sys_menu VALUES (2022, '班期查询', 2021, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:query', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2023, '班期新增', 2021, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:add', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2024, '班期修改', 2021, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2025, '班期删除', 2021, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:course:schedule:remove', '#', 'admin', SYSDATE(), '', NULL, '');

COMMIT;
