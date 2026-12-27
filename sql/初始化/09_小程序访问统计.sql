-- 小程序访问及登录 IP。时间使用北京时间，明细保留 30 天。
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS mp_traffic (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_type VARCHAR(8) NOT NULL,
    visitor_hash BINARY(32) NULL,
    session_hash BINARY(32) NULL,
    member_id BIGINT NULL,
    entry_page VARCHAR(40) NULL,
    ip VARBINARY(16) NULL,
    started_at DATETIME NOT NULL,
    last_seen_at DATETIME NOT NULL,
    UNIQUE KEY uk_mp_traffic_session (session_hash),
    KEY idx_mp_traffic_recent (event_type, started_at, id),
    KEY idx_mp_traffic_member (member_id, event_type, last_seen_at, id),
    KEY idx_mp_traffic_expire (started_at),
    CONSTRAINT chk_mp_traffic_type CHECK (
        (event_type='visit' AND visitor_hash IS NOT NULL AND session_hash IS NOT NULL)
        OR (event_type='login' AND member_id IS NOT NULL AND visitor_hash IS NULL AND session_hash IS NULL)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 不自动分配给现有业务角色。查看完整 IP 还需要客户列表和操作日志权限。
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,menu_type,perms,icon,create_by,create_time)
SELECT IF(EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2135),NULL,2135),
       '查看完整 IP',menu_id,13,'','F','business:customer:ip','#','admin',NOW()
FROM sys_menu
WHERE perms='business:customer:list' AND component='customer/index'
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms='business:customer:ip');
