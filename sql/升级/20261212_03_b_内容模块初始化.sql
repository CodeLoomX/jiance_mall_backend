-- 已有库升级脚本（可重复执行）：新增内容展示模块表结构、默认数据与菜单权限（B 模块分段 2500 ~ 2525）
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS cms_banner (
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

CREATE TABLE IF NOT EXISTS cms_intro_config (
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

CREATE TABLE IF NOT EXISTS cms_notice (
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

START TRANSACTION;

-- 仅当对应记录不存在时写入默认轮播与公告，避免覆盖已有运营数据
INSERT INTO cms_banner (id, title, subtitle, badge_text, image_url, theme_style, jump_type, jump_target, sort_order, status, del_flag, create_by, create_time)
SELECT 1, '建策科技 · 企业简介', '专注 ICT 认证培训与企业云产品服务', '新三板挂牌 · 830868', '/profile/banner/company.jpg', 'blue', 'company_intro', '', 1, '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM cms_banner WHERE id = 1);

INSERT INTO cms_banner (id, title, subtitle, badge_text, image_url, theme_style, jump_type, jump_target, sort_order, status, del_flag, create_by, create_time)
SELECT 2, '南京工匠学院介绍', '工业和工程数字技能赋能 · 精品视频课程', '市总工会授牌 · 省级重点扶持', '/profile/banner/academy.jpg', 'red', 'craftsman_intro', '', 2, '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM cms_banner WHERE id = 2);

INSERT INTO cms_banner (id, title, subtitle, badge_text, image_url, theme_style, jump_type, jump_target, sort_order, status, del_flag, create_by, create_time)
SELECT 3, 'H3C / 红帽认证线下实训班', '近期排期明确 · 全真机实验环境', '官方授权 · 线下真机', '/profile/banner/course.jpg', 'indigo', 'course_tab', '', 3, '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM cms_banner WHERE id = 3);

INSERT INTO cms_banner (id, title, subtitle, badge_text, image_url, theme_style, jump_type, jump_target, sort_order, status, del_flag, create_by, create_time)
SELECT 4, '移动云电脑 · Token算力直供', '企业采购专享 · 一键在线询价', '政企直供 · 在线询价', '/profile/banner/product.jpg', 'teal', 'product_tab', '', 4, '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM cms_banner WHERE id = 4);

INSERT IGNORE INTO cms_intro_config (id, config_key, title, content_json, del_flag, create_by, create_time)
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
SELECT 1, '12 月 H3CNE / 红帽 RHCE 线下真机实训班火热招生中', 'class_open',
       '本期线下班配备全真机实验环境，支持小程序在线支付直接锁定席位，开班前由教务统一安排入群。',
       '各位学员：12 月 H3CNE / 红帽 RHCE 线下真机实训班现已全面开放报名。本期班期配备建策科技软件大道实训中心全真机实验环境，由原厂认证讲师全程面授带教，支持小程序在线选班期与微信支付锁定席位，开班前教务老师将第一时间联系确认排班并拉群通知。',
       1, SYSDATE(), '2026-12-31 23:59:59', '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM cms_notice WHERE id = 1);

INSERT INTO cms_notice (id, title, category, summary, content, is_top, publish_time, expire_time, status, del_flag, create_by, create_time)
SELECT 2, '南京工匠学院首批 6 门职工数字化赋能示范精品课正式上线', 'academy_news',
       '覆盖园区网故障排错、Linux 自动化运维、AI 办公提效与等保安全加固，支持小程序高清点播与外链学习。',
       '南京工匠学院首批 6 门面向全市工会职工的数字化赋能示范精品课程已正式上线，内容覆盖企业园区网故障排查与核心路由实战、Linux 生产环境日常巡检与自动化运维、AI 办公提效及内网安全加固等紧缺方向，欢迎前往「工匠学院」板块免费学习。',
       0, SYSDATE(), '2027-03-31 23:59:59', '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM cms_notice WHERE id = 2);

INSERT INTO cms_notice (id, title, category, summary, content, is_top, publish_time, expire_time, status, del_flag, create_by, create_time)
SELECT 3, '政企客户批量采购移动云电脑与 AI Token 资源包享年度折扣', 'platform',
       '支持对公结算、正规专票及 1 对 1 技术顾问方案核价，点击产品商城即可在线提交询价单。',
       '为助力政企客户降本增效，即日起批量采购移动云电脑政企版/进阶版及 AI Token 算力资源包均可享受年度阶梯折扣，支持对公结算与正规增值税专票，并由专属销售顾问提供 1 对 1 选型核价服务。',
       0, SYSDATE(), '2027-01-31 23:59:59', '1', '0', 'admin', SYSDATE()
WHERE NOT EXISTS (SELECT 1 FROM cms_notice WHERE id = 3);

-- 幂等写入内容展示菜单及按钮权限（B 模块分段 2500 ~ 2525）
INSERT IGNORE INTO sys_menu VALUES (2500, '内容展示', 0, 3, 'content', NULL, '', '', 1, 0, 'M', '0', '0', '', 'documentation', 'admin', SYSDATE(), '', NULL, '小程序内容展示管理目录');
INSERT IGNORE INTO sys_menu VALUES (2501, '滚动栏管理', 2500, 1, 'banner', 'content/banner', '', '', 1, 0, 'C', '0', '0', 'business:content:banner:list', 'slider', 'admin', SYSDATE(), '', NULL, '首页滚动栏轮播管理');
UPDATE sys_menu SET icon = 'slider' WHERE menu_id = 2501 AND icon = 'picture';
INSERT IGNORE INTO sys_menu VALUES (2502, '滚动栏查询', 2501, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:query', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2503, '滚动栏新增', 2501, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:add', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2504, '滚动栏修改', 2501, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2505, '滚动栏删除', 2501, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:banner:remove', '#', 'admin', SYSDATE(), '', NULL, '');

INSERT IGNORE INTO sys_menu VALUES (2511, '介绍管理', 2500, 2, 'intro', 'content/intro', '', '', 1, 0, 'C', '0', '0', 'business:content:intro:query', 'edit', 'admin', SYSDATE(), '', NULL, '企业简介与工匠学院介绍配置');
INSERT IGNORE INTO sys_menu VALUES (2512, '介绍修改', 2511, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:intro:edit', '#', 'admin', SYSDATE(), '', NULL, '');

INSERT IGNORE INTO sys_menu VALUES (2521, '公告管理', 2500, 3, 'notice', 'content/notice', '', '', 1, 0, 'C', '0', '0', 'business:content:notice:list', 'message', 'admin', SYSDATE(), '', NULL, '面向小程序的公告管理');
INSERT IGNORE INTO sys_menu VALUES (2522, '公告查询', 2521, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:notice:query', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2523, '公告新增', 2521, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:notice:add', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2524, '公告修改', 2521, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:notice:edit', '#', 'admin', SYSDATE(), '', NULL, '');
INSERT IGNORE INTO sys_menu VALUES (2525, '公告删除', 2521, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'business:content:notice:remove', '#', 'admin', SYSDATE(), '', NULL, '');

COMMIT;
