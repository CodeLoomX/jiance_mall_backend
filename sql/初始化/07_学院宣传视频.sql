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
