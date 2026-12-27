-- MySQL 8。先执行 20261215_03。重复执行保留联系方式修改、图片命名、归档及角色授权。
CREATE TABLE IF NOT EXISTS biz_contact (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 name VARCHAR(80) NOT NULL, phone VARCHAR(32) NOT NULL DEFAULT '', wechat VARCHAR(80) NOT NULL DEFAULT '',
 qrcode_url VARCHAR(500) NOT NULL DEFAULT '', version INT NOT NULL DEFAULT 0,
 create_by VARCHAR(64), create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 update_by VARCHAR(64), update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS biz_image (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, url VARCHAR(500) COLLATE utf8mb4_bin NOT NULL UNIQUE,
 name VARCHAR(255) NOT NULL, bytes BIGINT, archived TINYINT NOT NULL DEFAULT 0,
 create_by VARCHAR(64), create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 KEY idx_image_page (archived,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE()
 AND table_name='biz_product' AND column_name='contact_id'), 'SELECT 1',
 'ALTER TABLE biz_product ADD contact_id BIGINT NULL COMMENT ''空值跟随公司客服'', ADD INDEX idx_contact(contact_id)');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE()
 AND table_name='biz_course' AND column_name='contact_id'), 'SELECT 1',
 'ALTER TABLE biz_course ADD contact_id BIGINT NULL COMMENT ''空值跟随公司客服'', ADD INDEX idx_contact(contact_id)');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

START TRANSACTION;
-- 公司配置只需一个引用。旧字段保留至首次保存，以兼容升级期间的旧版服务。
INSERT INTO biz_contact(name,phone,wechat,qrcode_url,create_by)
SELECT '公司客服', COALESCE(content_json->>'$.hotline',''), COALESCE(content_json->>'$.wechat',''),
 COALESCE(content_json->>'$.qrcodeUrl',''), 'migration'
FROM cms_intro_config WHERE config_key='company_profile' AND del_flag='0'
 AND content_json->>'$.contactId' IS NULL
 AND CONCAT_WS('',content_json->>'$.hotline',content_json->>'$.wechat',content_json->>'$.qrcodeUrl')<>'';
SET @company=IF(ROW_COUNT()=1,LAST_INSERT_ID(),NULL);
UPDATE cms_intro_config SET content_json=JSON_SET(content_json,'$.contactId',CAST(@company AS UNSIGNED)),update_time=update_time
 WHERE config_key='company_profile' AND @company IS NOT NULL;

-- 同名且所有渠道完全一致的老商品共用一条记录。已绑定的商品不受重复执行影响。
INSERT INTO biz_contact(name,phone,wechat,qrcode_url,create_by)
SELECT DISTINCT COALESCE(NULLIF(advisor_name,''),'商品顾问') COLLATE utf8mb4_bin,
 advisor_phone,advisor_wechat COLLATE utf8mb4_bin,qrcode_url COLLATE utf8mb4_bin,'migration'
FROM biz_product WHERE contact_id IS NULL AND del_flag='0' AND CONCAT(advisor_phone,advisor_wechat,qrcode_url)<>'';
UPDATE biz_product p JOIN biz_contact c ON c.create_by='migration'
 AND c.name=COALESCE(NULLIF(p.advisor_name,''),'商品顾问') COLLATE utf8mb4_bin
 AND c.phone=p.advisor_phone AND c.wechat=p.advisor_wechat COLLATE utf8mb4_bin AND c.qrcode_url=p.qrcode_url COLLATE utf8mb4_bin
 SET p.contact_id=c.id,p.update_time=p.update_time
 WHERE p.contact_id IS NULL AND p.del_flag='0' AND CONCAT(p.advisor_phone,p.advisor_wechat,p.qrcode_url)<>'';

-- 只索引业务配图，不扫描上传目录中的个人头像、附件等文件。
INSERT INTO biz_image(url,name,create_by)
SELECT DISTINCT path COLLATE utf8mb4_bin,LEFT(SUBSTRING_INDEX(path,'/',-1),255),'migration'
FROM (
 SELECT image_url COLLATE utf8mb4_bin AS path FROM cms_banner
 UNION ALL SELECT cover_url COLLATE utf8mb4_bin FROM biz_course
 UNION ALL SELECT icon_url COLLATE utf8mb4_bin FROM biz_course_category
 UNION ALL SELECT icon_url COLLATE utf8mb4_bin FROM biz_product
 UNION ALL SELECT qrcode_url COLLATE utf8mb4_bin FROM biz_contact
 UNION ALL SELECT content_json->>'$.logoUrl' COLLATE utf8mb4_bin FROM cms_intro_config
 UNION ALL SELECT content_json->>'$.coverUrl' COLLATE utf8mb4_bin FROM cms_intro_config
 UNION ALL SELECT j.src COLLATE utf8mb4_bin FROM cms_intro_config i JOIN JSON_TABLE(i.content_json,'$.images[*]' COLUMNS(src VARCHAR(500) PATH '$')) j
) images
WHERE path REGEXP '^(/profile/(eos/)?(upload|banner)/|/static/images/|https?://)' AND path NOT LIKE '%/avatar/%'
ON DUPLICATE KEY UPDATE id=biz_image.id;

INSERT INTO sys_menu SELECT 2531,'联系方式',2500,5,'contact','content/contact','','',1,0,'C','0','0','business:contact:list','phone','admin',NOW(),'',NULL,''
 WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2531 OR perms='business:contact:list');
INSERT INTO sys_menu SELECT 2532,'维护联系方式',2531,1,'',NULL,'','',1,0,'F','0','0','business:contact:edit','#','admin',NOW(),'',NULL,''
 WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2532 OR perms='business:contact:edit');
INSERT INTO sys_menu SELECT 2533,'删除联系方式',2531,2,'',NULL,'','',1,0,'F','0','0','business:contact:remove','#','admin',NOW(),'',NULL,''
 WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2533 OR perms='business:contact:remove');
INSERT INTO sys_menu SELECT 2541,'图片素材',2500,6,'gallery','content/gallery','','',1,0,'C','0','0','business:gallery:list','picture','admin',NOW(),'',NULL,''
 WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2541 OR perms='business:gallery:list');
INSERT INTO sys_menu SELECT 2542,'管理图片',2541,1,'',NULL,'','',1,0,'F','0','0','business:gallery:edit','#','admin',NOW(),'',NULL,''
 WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2542 OR perms='business:gallery:edit');
INSERT INTO sys_menu SELECT 2134,'查看微信 OpenID',2121,12,'',NULL,'','',1,0,'F','0','0','business:customer:openid','#','admin',NOW(),'',NULL,''
 WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=2134 OR perms='business:customer:openid');
COMMIT;
