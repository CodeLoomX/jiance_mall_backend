CREATE TABLE IF NOT EXISTS biz_academy_video (
    id                 CHAR(32)     NOT NULL PRIMARY KEY,
    title              VARCHAR(100) NOT NULL,
    published          TINYINT(1)   NOT NULL DEFAULT 0,
    active_asset_id    CHAR(32) DEFAULT NULL,
    pending_asset_id   CHAR(32) DEFAULT NULL,
    published_at       DATETIME DEFAULT NULL,
    update_by          VARCHAR(64) NOT NULL,
    create_time        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_academy_video_public (published, published_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学院宣传视频';

CREATE TABLE IF NOT EXISTS biz_academy_video_asset (
    id           CHAR(32) NOT NULL PRIMARY KEY,
    video_id     CHAR(32) NOT NULL,
    status       VARCHAR(12) NOT NULL DEFAULT 'QUEUED',
    duration_sec INT DEFAULT NULL,
    run_id       CHAR(32) DEFAULT NULL,
    lease_until  DATETIME DEFAULT NULL,
    error_msg    VARCHAR(200) DEFAULT NULL,
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_academy_asset_queue (status, lease_until, create_time),
    KEY idx_academy_asset_video (video_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宣传视频源文件和处理版本';

UPDATE cms_banner SET subtitle = '学院风采 · 宣传视频'
WHERE jump_type = 'craftsman_intro' AND subtitle = '职工数字技能实训 · 精品视频课程';

UPDATE cms_notice
SET title = '南京工匠学院介绍与宣传展示',
    summary = '在「工匠学院」了解学院概况与培训方向。',
    content = '打开小程序「工匠学院」即可查看学院介绍、优势与培训方向。已发布的宣传视频会在「宣传视频」栏目展示。'
WHERE category = 'academy_news'
  AND title = '南京工匠学院首批 6 门职工数字化赋能示范精品课正式上线'
  AND summary = '覆盖园区网故障排错、Linux 自动化运维、AI 办公提效与等保安全加固，支持小程序高清点播与外链学习。';
