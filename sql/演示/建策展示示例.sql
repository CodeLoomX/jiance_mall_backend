-- 本地展示库完成初始化后单独执行。课程学费、商品报价和配置采用项目演示值。
-- 重复执行保留已有资料、已占用的首页快捷位和运营人员对示例的修改。
SET NAMES utf8mb4;
START TRANSACTION;
SET @nl = CHAR(10 USING utf8mb4);

-- 企业资料沿用《一期示例》的公司官网、地址、客服和接待时间。
INSERT INTO biz_contact (name, phone, create_by)
SELECT '公司客服', '025-84804339', 'demo-company'
FROM (SELECT 1) seed
LEFT JOIN cms_intro_config i ON i.config_key = 'company_profile'
LEFT JOIN biz_contact c ON c.phone = '025-84804339' OR c.create_by = 'demo-company'
WHERE i.id IS NULL AND c.id IS NULL;

INSERT INTO cms_intro_config (config_key, title, content_json, create_by)
SELECT 'company_profile', '建策科技',
    JSON_OBJECT(
        'summary', CONCAT_WS(@nl,
            '**南京建策科技股份有限公司**成立于 2004 年，总部位于南京，为企业提供信息与通信技术（ICT）服务。',
            '## 业务方向',
            '- 工程师培训与 H3C、红帽认证辅导',
            '- Pearson VUE 考试服务',
            '- 系统集成、技术服务与人才派遣',
            '## 发展历程',
            '2008 年取得 H3C 授权培训中心资质，2013 年成为红帽授权合作伙伴。2014 年 7 月，建策在全国中小企业股份转让系统挂牌。'),
        'stockCode', '830868', 'website', 'http://www.jiancenj.com',
        'tags', JSON_ARRAY('ICT 技术服务','H3C 认证培训','红帽认证培训','Pearson VUE 考试服务','系统集成','南京工匠学院建设点'),
        'contactId', c.id, 'address', '南京市玄武区珠江路185号佳汇大厦4楼403室',
        'mapPoint', '118.787944,32.050165',
        'workHours', '周一至周五 08:30-17:30',
        'serviceHours', JSON_ARRAY(
            JSON_OBJECT('day',1,'start','08:30','end','17:30'),
            JSON_OBJECT('day',2,'start','08:30','end','17:30'),
            JSON_OBJECT('day',3,'start','08:30','end','17:30'),
            JSON_OBJECT('day',4,'start','08:30','end','17:30'),
            JSON_OBJECT('day',5,'start','08:30','end','17:30'))),
    'demo-company'
FROM biz_contact c
LEFT JOIN cms_intro_config i ON i.config_key = 'company_profile'
WHERE i.id IS NULL AND c.phone = '025-84804339'
ORDER BY c.id LIMIT 1;

-- 佳汇大厦楼宇中心，基于 OpenStreetMap way 1566814539（© OpenStreetMap contributors）换算为 GCJ-02。
UPDATE cms_intro_config
SET content_json = JSON_SET(content_json, '$.mapPoint', '118.787944,32.050165')
WHERE config_key='company_profile' AND create_by='demo-company' AND del_flag='0' AND update_time IS NULL
  AND content_json->>'$.address' = '南京市玄武区珠江路185号佳汇大厦4楼403室'
  AND JSON_CONTAINS_PATH(content_json,'one','$.mapPoint')=0;

-- 仅当原学院配置与本机初始排版样例完全相同时补全展示资料。
SET @overview = CONCAT_WS(@nl,
    '建策科技依托**南京工匠学院**建设点，面向产业工人开展新一代信息技术培训。',
    '## 实训特色', '- 网络运维与故障排查', '- Linux 系统管理', '- 云计算项目实操');
SET @academy = JSON_OBJECT(
    'overview', @overview, 'coverUrl', '',
    'awardTitle', '2025 年南京工匠学院建设点',
    'supportLevel', '2026 年江苏省总工会重点支持建设工匠学院',
    'directions', JSON_ARRAY('网络运维','Linux 系统','云计算与 AI','信息安全'),
    'advantages', JSON_ARRAY(
        JSON_OBJECT('title','工程实训','description','围绕**园区网络**和服务器运维，练习设备配置、故障定位与业务恢复。'),
        JSON_OBJECT('title','校企联合培养','description','将建策与高校合编的《网络工程案例》等教材用于实训，把课堂练习与岗位任务结合起来。')));

UPDATE cms_intro_config
SET content_json = @academy, update_by = 'demo-academy'
WHERE config_key = 'craftsman_academy' AND title = '南京工匠学院' AND del_flag = '0'
  AND create_by = 'admin' AND update_time IS NULL
  AND content_json = JSON_OBJECT('overview', @overview, 'coverUrl', '', 'advantages', JSON_ARRAY(), 'awardTitle', '', 'supportLevel', '');

INSERT INTO cms_intro_config (config_key, title, content_json, create_by)
SELECT 'craftsman_academy', '南京工匠学院', @academy, 'demo-academy'
FROM (SELECT 1) seed
LEFT JOIN cms_intro_config i ON i.config_key = 'craftsman_academy'
WHERE i.id IS NULL;

-- 首页轮播使用后台和小程序均已内置的企业背景与学院徽标。
INSERT INTO cms_banner (title, subtitle, badge_text, image_url, theme_style, jump_type, sort_order, create_by)
SELECT s.title, s.subtitle, s.badge, s.url, s.theme, s.kind, s.position_no, s.actor
FROM (
    SELECT '建策科技' title, 'ICT 技术服务与工程师培训' subtitle, '证券代码 830868' badge,
           '/profile/banner/company.jpg' url, 'blue' theme, 'company_intro' kind,
           'company_profile' config_key, 1 position_no, 'demo-company' actor
    UNION ALL
    SELECT '南京工匠学院', '网络运维与云计算实训', '南京工匠学院建设点',
           '/profile/banner/academy.jpg', 'blue', 'craftsman_intro', 'craftsman_academy', 2, 'demo-academy'
) s
JOIN cms_intro_config i ON i.config_key = s.config_key AND i.del_flag = '0'
LEFT JOIN cms_banner b ON b.jump_type = s.kind OR b.create_by = s.actor
WHERE b.id IS NULL;

INSERT INTO biz_image (url, name, create_by)
SELECT DISTINCT b.image_url, SUBSTRING_INDEX(b.image_url, '/', -1), 'demo-banner'
FROM cms_banner b LEFT JOIN biz_image i ON i.url = b.image_url
WHERE b.image_url IN ('/profile/banner/company.jpg', '/profile/banner/academy.jpg')
  AND b.del_flag = '0' AND i.id IS NULL;

INSERT INTO cms_notice (title, category, summary, content, is_top, publish_time, status, create_by)
SELECT s.title, s.category, s.summary, s.content, s.pinned, NOW(), '1', s.actor
FROM (
    SELECT 'H3CNE 与红帽 RHCE 实训咨询指南' title, 'class_open' category,
           '根据工作方向选择网络运维或 Linux 系统管理实训。' summary,
           CONCAT_WS(@nl, '## 如何选择实训方向',
               '- **H3CNE** 适合希望掌握交换、路由和网络排错的学员。',
               '- **红帽 RHCE** 适合希望用 Ansible 批量管理 Linux 主机的工程师。',
               '进入课程详情，点击「联系顾问」即可咨询上课时间和地点。') content,
           1 pinned, 'demo-course-guide' actor
    UNION ALL
    SELECT '南京工匠学院实训方向介绍', 'academy_news',
           '从网络排错到云计算，了解建策科技的数字技能实训。',
           CONCAT_WS(@nl, '南京工匠学院建设点面向产业工人开展**数字技能实训**。',
               '在学院介绍中可以了解实训方向、工程案例和校企合作情况。'),
           0, 'demo-academy-news'
) s
JOIN cms_notice_category k ON k.code = s.category AND k.status = '1' AND k.del_flag = '0'
LEFT JOIN cms_notice n ON n.title = s.title OR n.create_by = s.actor
WHERE n.id IS NULL;

-- 两门课程跟随认证类别图标，两件商品使用现有云电脑和 AI 图标。均通过公司客服咨询。
INSERT INTO biz_course (name, short_title, category, price_fen, total_hours, training_days, hours_desc,
                        teaching_mode, audience, intro, online_pay_enabled, is_home_recommend, sort_order, status, create_by)
SELECT s.name, s.name, s.category, s.fen, s.hours_count, s.days_count,
       CONCAT(s.hours_count, '课时（', s.days_count, '天）'), '线下实训', s.audience, s.intro, 0, 1, s.position_no, '1', s.actor
FROM (
    SELECT 'H3CNE 认证培训' name, 'H3C' category, 250000 fen, 40 hours_count, 5 days_count,
           '网络运维人员与企业 IT 技术人员' audience,
           CONCAT_WS(@nl, '围绕企业园区网，练习**路由交换**配置与故障排查。',
               '## 实训内容', '- 划分 VLAN，配置跨网段通信', '- 检查路由表和接口状态，定位网络中断原因') intro,
           1 position_no, 'demo-h3cne' actor
    UNION ALL
    SELECT '红帽 RHCE 认证培训', 'RedHat', 380000, 48, 6, 'Linux 系统管理员与云计算运维人员',
           CONCAT_WS(@nl, '使用 **Ansible** 自动完成多台 Linux 主机的日常运维任务。',
               '## 实训内容', '- 管理主机清单、用户和系统服务', '- 编写并执行 Playbook，验证配置结果'),
           2, 'demo-rhce'
) s
JOIN biz_course_category k ON k.code = s.category AND k.status = '1' AND k.del_flag = '0'
LEFT JOIN biz_course c ON c.name = s.name OR c.create_by = s.actor
WHERE c.id IS NULL;

INSERT INTO biz_product (source_key, name, category, home_tag, sub_label, icon_type, intro, content,
                         price_label, tags, specs, shortcut, is_home_recommend, sort_order, status, create_by)
SELECT s.source_key, s.name, '云产品', s.home_tag, s.sub_label, s.icon_type, s.intro, s.content,
       s.price_label, s.tags, s.specs, IF(slot.id IS NULL, s.position_no, NULL), 1, s.position_no, '1', 'demo-product'
FROM (
    SELECT 'p-cloud-pc' source_key, '移动云电脑政企版' name, '4核8G 云端办公' home_tag,
           '多终端接入' sub_label, 'monitor' icon_type, '为企业员工提供统一管理的云桌面，支持跨设备办公。' intro,
           CONCAT_WS(@nl, '## 适用场景', '- 分支机构共享统一的办公环境', '- 按项目周期调整云桌面数量与规格',
               '选型时请说明**使用人数**和常用软件。') content,
           '¥99/月起' price_label, '云桌面,企业办公' tags,
           JSON_ARRAY(JSON_OBJECT('name','规格','value','4核8G / 8核16G'), JSON_OBJECT('name','终端','value','电脑、平板、手机')) specs,
           1 position_no
    UNION ALL
    SELECT 'p-token', 'AI Token 资源包', '企业级算力额度', '按需配置', 'ai',
           '为企业知识库、智能问答和研发助手提供模型调用额度。',
           CONCAT_WS(@nl, '## 如何估算用量', '- 统计每日请求次数和平均输入输出长度', '- 按所选模型估算月度调用量',
               '联系顾问确认**模型范围**和额度有效期。'),
           '¥199起', 'AI,模型调用',
           JSON_ARRAY(JSON_OBJECT('name','额度','value','按百万 Token 选配'), JSON_OBJECT('name','服务','value','接口接入指导')),
           2
) s
LEFT JOIN biz_product p ON p.source_key = s.source_key OR p.name = s.name
LEFT JOIN biz_product slot ON slot.shortcut = s.position_no
WHERE p.id IS NULL;

COMMIT;
