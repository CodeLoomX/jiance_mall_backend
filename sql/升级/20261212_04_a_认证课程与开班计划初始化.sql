-- 已有库升级脚本（可重复执行）：新增认证课程与开班计划表结构与菜单权限（A 模块分段 2000 ~ 2025）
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

-- 正式升级不插入示例记录。空白演示库完成全部升级后可单独执行 sql/演示/一期示例.sql。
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
