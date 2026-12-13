-- 已有库升级脚本（可重复执行）：新增内容展示模块表结构与菜单权限（B 模块分段 2500 ~ 2525）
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

-- 正式升级不插入示例记录。空白演示库完成全部升级后可单独执行 sql/演示/一期示例.sql。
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
