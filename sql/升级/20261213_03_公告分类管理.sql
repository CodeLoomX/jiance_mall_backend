-- 增量升级：公告分类动态管理表 cms_notice_category（可重复执行）
CREATE TABLE IF NOT EXISTS cms_notice_category (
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
    ('platform', '平台公告', 3, '1', '0', 'admin')
ON DUPLICATE KEY UPDATE
    del_flag = VALUES(del_flag);
