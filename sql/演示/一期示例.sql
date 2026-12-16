-- 仅供空白演示库在 06 后手动执行，人数为模拟占位，不代表支付。
SET NAMES utf8mb4;
-- 默认种子数据（内容模块）
-- ----------------------------
INSERT IGNORE INTO cms_banner (id, title, subtitle, badge_text, image_url, theme_style, jump_type, jump_target, sort_order, status, del_flag, create_by, create_time)
VALUES
(1, '建策科技 · 企业简介', '专注 ICT 认证培训与企业云产品服务', '新三板挂牌 · 830868', '/profile/banner/company.jpg', 'blue', 'company_intro', '', 1, '1', '0', 'admin', SYSDATE()),
(2, '南京工匠学院介绍', '职工数字技能实训 · 精品视频课程', '南京工匠学院建设点 · 省总工会重点支持', '/profile/banner/academy.jpg', 'red', 'craftsman_intro', '', 2, '1', '0', 'admin', SYSDATE()),
(3, 'H3C / 红帽认证线下实训班', '认证培训 · 线下实训', '官方授权 · 线下真机', '/profile/banner/course.jpg', 'indigo', 'course_tab', '', 3, '1', '0', 'admin', SYSDATE()),
(4, '移动云电脑 · Token算力直供', '企业采购专享 · 一键在线询价', '政企直供 · 在线询价', '/profile/banner/product.jpg', 'teal', 'product_tab', '', 4, '1', '0', 'admin', SYSDATE());

-- 资料来源（2026-12-14 核对）
-- http://www.jiancenj.com/gongsijianjie/  公司简介
-- http://www.jiancenj.com/fazhanlicheng/  建策大事记
-- http://www.jiancenj.com/lianxiwomen/  总部地址、热线及服务时间
-- http://www.jiancenj.com/xinwendongtai/497.html  2025 年南京工匠学院建设点
-- http://www.jiancenj.com/xinwendongtai/562.html  2026 年江苏省总工会重点支持建设名单
INSERT INTO biz_contact(name,phone,create_by)
SELECT '公司客服','025-84804339','demo' WHERE NOT EXISTS (SELECT 1 FROM cms_intro_config WHERE config_key='company_profile');
SET @demo_contact=LAST_INSERT_ID();
INSERT INTO biz_image(url,name,create_by)
SELECT image_url,SUBSTRING_INDEX(image_url,'/',-1),'demo' FROM cms_banner WHERE image_url LIKE '/profile/banner/%'
ON DUPLICATE KEY UPDATE id=biz_image.id;

INSERT IGNORE INTO cms_intro_config (id, config_key, title, content_json, del_flag, create_by, create_time)
VALUES
(1, 'company_profile', '建策科技',
    JSON_OBJECT(
        'tags', JSON_ARRAY('ICT 技术服务',
            'H3C 认证培训',
            '红帽认证培训',
            'Pearson VUE 考试服务',
            '系统集成',
            '南京工匠学院建设点'),
        'images', JSON_ARRAY(),
        'contactId', CAST(@demo_contact AS UNSIGNED),
        'address', '南京市玄武区珠江路185号佳汇大厦4楼403室',
        'logoUrl', '',
        'summary', CONCAT('南京建策科技股份有限公司成立于 2004 年，总部位于南京。公司为企业提供信息与通信技术（ICT）服务，业务涵盖工程师培训、人才派遣、系统集成和技术服务。', CHAR(10 USING utf8mb4), '', CHAR(10 USING utf8mb4), '建策于 2008 年取得 H3C 授权培训中心资质，2013 年成为红帽授权合作伙伴。除认证培训外，公司还提供 Pearson VUE 等考试服务。', CHAR(10 USING utf8mb4), '', CHAR(10 USING utf8mb4), '2014 年 7 月 16 日，建策在全国中小企业股份转让系统挂牌，证券代码 830868。2020 年入选江苏省产教融合型试点企业，2023 年入选江苏省职业教育教师企业实践基地。'),
        'website', 'http://www.jiancenj.com',
        'stockCode', '830868',
        'workHours', CONCAT('周一 08:30-17:30', CHAR(10 USING utf8mb4), '周二 08:30-17:30', CHAR(10 USING utf8mb4), '周三 08:30-17:30', CHAR(10 USING utf8mb4), '周四 08:30-17:30', CHAR(10 USING utf8mb4), '周五 08:30-17:30'),
        'serviceHours', JSON_ARRAY(JSON_OBJECT('day', 1, 'start', '08:30', 'end', '17:30'),
            JSON_OBJECT('day', 2, 'start', '08:30', 'end', '17:30'),
            JSON_OBJECT('day', 3, 'start', '08:30', 'end', '17:30'),
            JSON_OBJECT('day', 4, 'start', '08:30', 'end', '17:30'),
            JSON_OBJECT('day', 5, 'start', '08:30', 'end', '17:30'))
    ),
    '0', 'admin', SYSDATE()),
(2, 'craftsman_academy', '南京工匠学院',
    JSON_OBJECT(
        'overview', CONCAT('建策科技依托南京工匠学院建设点，面向产业工人开展新一代信息技术培训。学员可以围绕网络运维、系统管理和云计算等岗位需求，结合实际项目练习操作和排错。', CHAR(10 USING utf8mb4), '', CHAR(10 USING utf8mb4), '2025 年 10 月，南京建策科技股份有限公司入选南京工匠学院建设点。2026 年 10 月，江苏省总工会将建策列入年度重点支持建设的工匠学院名单。', CHAR(10 USING utf8mb4), '', CHAR(10 USING utf8mb4), '学院计划联合院校和行业专家，采用项目课堂、名师带徒等方式开展实训，并参与产业工人轮训，让在岗职工有更多持续学习的机会。'),
        'advantages', JSON_ARRAY(JSON_OBJECT('title', '校企联合培养', 'description', '建策与高校共同编写了《网络工程案例》《网络工程设计与实施》等教材，学院将校企合作经验用于技术人才培养。'),
            JSON_OBJECT('title', '项目课堂与带教', 'description', '学院计划把企业项目带进课堂，由行业专家和技术骨干带领学员分步骤完成任务、复盘操作难点。'),
            JSON_OBJECT('title', '工程实训资源', 'description', '依托建策的实训基地和工程师团队，结合政务云实施、运维等项目经验，帮助学员理解实际工作场景。'),
            JSON_OBJECT('title', '在岗职工轮训', 'description', '学院计划参与产业工人轮训，结合工作安排组织技能培训，方便在岗职工持续提升专业能力。')),
        'awardTitle', '2025 年南京工匠学院建设点',
        'directions', JSON_ARRAY('网络运维',
            'Linux 系统',
            '云与 AI 赋能',
            '安全与实操'),
        'supportLevel', '2026 年江苏省总工会重点支持建设工匠学院',
        'storageQuotaGb', 20,
        'plannedCourseCount', 20
    ),
    '0', 'admin', SYSDATE());

INSERT IGNORE INTO cms_notice (id, title, category, summary, content, is_top, publish_time, expire_time, status, del_flag, create_by, create_time)
VALUES
(1, '12 月 H3CNE / 红帽 RHCE 线下真机实训班火热招生中', 'class_open',
 'H3CNE 和红帽 RHCE 课程均提供真机实训。报名后，教务会联系您确认上课时间。',
 '12 月 H3CNE 和红帽 RHCE 线下真机实训课程开放报名。课程由原厂认证讲师面授，在建策科技软件大道实训中心开展真机练习。您可以在报名时备注方便上课的时间。付款后，教务会根据报名人数和学员时间安排班级。排班后，可在小程序「我的订单」查看上课时间和地点。',
 1, SYSDATE(), '2026-12-31 23:59:59', '1', '0', 'admin', SYSDATE()),
(2, '南京工匠学院首批 6 门职工数字化赋能示范精品课正式上线', 'academy_news',
 '覆盖园区网故障排错、Linux 自动化运维、AI 办公提效与等保安全加固，支持小程序高清点播与外链学习。',
 '南京工匠学院首批 6 门面向全市工会职工的数字化赋能示范精品课程已正式上线，内容覆盖企业园区网故障排查与核心路由实战、Linux 生产环境日常巡检与自动化运维、AI 办公提效及内网安全加固等紧缺方向，欢迎前往「工匠学院」板块免费学习。',
 0, SYSDATE(), '2027-03-31 23:59:59', '1', '0', 'admin', SYSDATE()),
(3, '政企客户批量采购移动云电脑与 AI Token 资源包享年度折扣', 'platform',
 '支持对公结算、正规专票及 1 对 1 技术顾问方案核价，点击产品商城即可在线提交询价单。',
 '为助力政企客户降本增效，即日起批量采购移动云电脑政企版/进阶版及 AI Token 算力资源包均可享受年度阶梯折扣，支持对公结算与正规增值税专票，并由专属销售顾问提供 1 对 1 选型核价服务。',
 0, SYSDATE(), '2027-01-31 23:59:59', '1', '0', 'admin', SYSDATE());

-- 默认种子数据（认证课程与开班计划）
-- ----------------------------
INSERT IGNORE INTO biz_course (id, name, short_title, category, price_fen, hours_desc, total_hours, training_days, teaching_mode, audience, delivery_desc, cover_url, intro, is_home_recommend, sort_order, status, del_flag, create_by, create_time)
VALUES
(1, 'H3CNE 认证培训', 'H3CNE 认证培训', 'H3C', 250000, '40课时（5天）', 40, 5, '线下实训', '网络运维与 IT 从业人员', '', '', '系统讲解网络基础与路由交换核心技术，线下实训面授，真实机架实验环境，原厂认证讲师手把手带教。', 1, 1, '1', '0', 'admin', SYSDATE()),
(2, 'H3CSE 认证培训', 'H3CSE 高级路由交换班', 'H3C', 420000, '64课时（8天）', 64, 8, '线下实训', '具备网络基础的运维与集成工程师', '周末精讲', '', '深入大中型企业网络路由交换、安全与高可用架构，真机实验实战，夯实中级认证技能。', 1, 6, '1', '0', 'admin', SYSDATE()),
(3, 'H3CPME 认证培训', 'H3CPME 项目管理认证', 'H3C', 680000, '48课时（6天）', 48, 6, '线下实训', 'IT 项目经理与售前交付骨干', '', '', '聚焦网络工程项目管理与全周期交付规范，结合真实政企案例讲透交付流程与风险管控。', 0, 3, '1', '0', 'admin', SYSDATE()),
(4, 'H3C WLAN 无线认证', 'H3C WLAN 无线规划班', 'H3C', 680000, '40课时（5天）', 40, 5, '线下实训', '企业无线网络规划与运维工程师', '', '', '覆盖 Wi-Fi 6/7 园区无线网络规划、AC+AP 漫游优化、射频调优与排错实战。', 0, 4, '1', '0', 'admin', SYSDATE()),
(5, 'H3CIE 认证培训', 'H3CIE 专家冲刺班', 'H3C', 1280000, '96课时（12天）', 96, 12, '线下实训', '资深网络架构师与高级技术专家', '专家冲刺', '', '面向互联网专家级认证，提供全真 LAB 拓扑模拟、故障排错精讲与 1 对 1 考前辅导。', 0, 5, '1', '0', 'admin', SYSDATE()),
(6, '红帽 RHCE 认证培训', '红帽 RHCE 认证培训', 'RedHat', 380000, '48课时（6天）', 48, 6, '线下实训', 'Linux 系统运维与云计算从业者', '全日制脱产', '', '紧贴企业生产环境，系统掌握 RHEL 系统管理、Ansible 自动化运维与核心服务部署。', 1, 2, '1', '0', 'admin', SYSDATE()),
(7, '红帽 RHCSE 认证培训', '红帽 RHCSE 架构安全班', 'RedHat', 560000, '56课时（7天）', 56, 7, '线下实训', '具备 Linux 基础的系统架构与安全工程师', '', '', '聚焦企业级 Linux 高级安全加固、容器平台与高可用集群运维实践。', 0, 7, '1', '0', 'admin', SYSDATE());

INSERT IGNORE INTO biz_course_schedule (id, course_id, schedule_name, start_date, location, capacity, enrolled_count, enroll_status, enrollment_open, version, del_flag, create_by, create_time)
VALUES
(1, 1, '近期线下班', '2026-12-18', '南京软件大道实训室 A', 20, 14, 'open', 1, 0, '0', 'admin', SYSDATE()),
(2, 1, '下期预约班', '2027-01-12', '南京软件大道实训室 A', 20, 6, 'open', 1, 0, '0', 'admin', SYSDATE()),
(3, 2, '12月周末精讲班', '2026-12-21', '南京软件大道实训室 B', 16, 13, 'nearly_full', 1, 0, '0', 'admin', SYSDATE()),
(4, 5, 'H3CIE 专家冲刺班', '2026-12-26', '南京总部实验室 3F', 12, 9, 'nearly_full', 1, 0, '0', 'admin', SYSDATE()),
(5, 6, 'RHCE 全日制脱产班', '2026-12-22', '南京软件大道 Linux 实验室', 18, 11, 'open', 1, 0, '0', 'admin', SYSDATE());
