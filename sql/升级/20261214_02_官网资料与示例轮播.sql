-- 资料来源（2026-12-14 核对）
-- http://www.jiancenj.com/gongsijianjie/  公司简介
-- http://www.jiancenj.com/fazhanlicheng/  建策大事记
-- http://www.jiancenj.com/lianxiwomen/  总部地址、热线及服务时间
-- http://www.jiancenj.com/xinwendongtai/497.html  2025 年南京工匠学院建设点
-- http://www.jiancenj.com/xinwendongtai/562.html  2026 年江苏省总工会重点支持建设名单
-- 只更新匹配原示例值的资料，保留运营已维护的字段和学院课程规划。
SET NAMES utf8mb4;
START TRANSACTION;
UPDATE cms_intro_config
SET content_json=JSON_MERGE_PATCH(content_json, JSON_OBJECT(
        'summary', CONCAT('南京建策科技股份有限公司成立于 2004 年，总部位于南京。公司为企业提供信息与通信技术（ICT）服务，业务涵盖工程师培训、人才派遣、系统集成和技术服务。', CHAR(10 USING utf8mb4), '', CHAR(10 USING utf8mb4), '建策于 2008 年取得 H3C 授权培训中心资质，2013 年成为红帽授权合作伙伴。除认证培训外，公司还提供 Pearson VUE 等考试服务。', CHAR(10 USING utf8mb4), '', CHAR(10 USING utf8mb4), '2014 年 7 月 16 日，建策在全国中小企业股份转让系统挂牌，证券代码 830868。2020 年入选江苏省产教融合型试点企业，2023 年入选江苏省职业教育教师企业实践基地。'),
        'website', 'http://www.jiancenj.com',
        'hotline', '025-84804339',
        'dialNumber', '02584804339',
        'wechat', '',
        'address', '南京市玄武区珠江路185号佳汇大厦4楼403室',
        'serviceHours', JSON_ARRAY(JSON_OBJECT('day', 1, 'start', '08:30', 'end', '17:30'),
            JSON_OBJECT('day', 2, 'start', '08:30', 'end', '17:30'),
            JSON_OBJECT('day', 3, 'start', '08:30', 'end', '17:30'),
            JSON_OBJECT('day', 4, 'start', '08:30', 'end', '17:30'),
            JSON_OBJECT('day', 5, 'start', '08:30', 'end', '17:30')),
        'workHours', CONCAT('周一 08:30-17:30', CHAR(10 USING utf8mb4), '周二 08:30-17:30', CHAR(10 USING utf8mb4), '周三 08:30-17:30', CHAR(10 USING utf8mb4), '周四 08:30-17:30', CHAR(10 USING utf8mb4), '周五 08:30-17:30'),
        'tags', JSON_ARRAY('ICT 技术服务',
            'H3C 认证培训',
            '红帽认证培训',
            'Pearson VUE 考试服务',
            '系统集成',
            '南京工匠学院建设点')
    )),
    update_by='admin', update_time=NOW()
WHERE config_key='company_profile'
  AND del_flag='0'
  AND JSON_UNQUOTE(JSON_EXTRACT(content_json,'$.summary'))='专注 H3C、红帽认证线下培训，提供移动云电脑、Token 及 IT 产品服务。'
  AND JSON_UNQUOTE(JSON_EXTRACT(content_json,'$.website')) IN ('https://www.jiancenj.com','www.jiancenj.com')
  AND JSON_UNQUOTE(JSON_EXTRACT(content_json,'$.hotline'))='025-86208368'
  AND JSON_UNQUOTE(JSON_EXTRACT(content_json,'$.wechat'))='jiance_edu01'
  AND JSON_UNQUOTE(JSON_EXTRACT(content_json,'$.address'))='南京市雨花台区软件大道180号建策实训中心'
  AND JSON_EXTRACT(content_json,'$.serviceHours')=JSON_ARRAY(JSON_OBJECT('day', 1, 'end', '18:30', 'start', '09:00'),
            JSON_OBJECT('day', 2, 'end', '18:30', 'start', '09:00'),
            JSON_OBJECT('day', 3, 'end', '18:30', 'start', '09:00'),
            JSON_OBJECT('day', 4, 'end', '18:30', 'start', '09:00'),
            JSON_OBJECT('day', 5, 'end', '18:30', 'start', '09:00'),
            JSON_OBJECT('day', 6, 'end', '18:30', 'start', '09:00'),
            JSON_OBJECT('day', 7, 'end', '18:30', 'start', '09:00'))
  AND JSON_EXTRACT(content_json,'$.tags')=JSON_ARRAY('新三板挂牌 · 830868',
            'H3C授权培训中心',
            '红帽认证培训伙伴',
            '南京工匠学院共建单位');

UPDATE cms_intro_config
SET content_json=JSON_MERGE_PATCH(content_json, JSON_OBJECT(
        'awardTitle', '2025 年南京工匠学院建设点',
        'supportLevel', '2026 年江苏省总工会重点支持建设工匠学院',
        'overview', CONCAT('建策科技依托南京工匠学院建设点，面向产业工人开展新一代信息技术培训。学员可以围绕网络运维、系统管理和云计算等岗位需求，结合实际项目练习操作和排错。', CHAR(10 USING utf8mb4), '', CHAR(10 USING utf8mb4), '2025 年 10 月，南京建策科技股份有限公司入选南京工匠学院建设点。2026 年 10 月，江苏省总工会将建策列入年度重点支持建设的工匠学院名单。', CHAR(10 USING utf8mb4), '', CHAR(10 USING utf8mb4), '学院计划联合院校和行业专家，采用项目课堂、名师带徒等方式开展实训，并参与产业工人轮训，让在岗职工有更多持续学习的机会。'),
        'advantages', JSON_ARRAY(JSON_OBJECT('title', '校企联合培养', 'description', '建策与高校共同编写了《网络工程案例》《网络工程设计与实施》等教材，学院将校企合作经验用于技术人才培养。'),
            JSON_OBJECT('title', '项目课堂与带教', 'description', '学院计划把企业项目带进课堂，由行业专家和技术骨干带领学员分步骤完成任务、复盘操作难点。'),
            JSON_OBJECT('title', '工程实训资源', 'description', '依托建策的实训基地和工程师团队，结合政务云实施、运维等项目经验，帮助学员理解实际工作场景。'),
            JSON_OBJECT('title', '在岗职工轮训', 'description', '学院计划参与产业工人轮训，结合工作安排组织技能培训，方便在岗职工持续提升专业能力。'))
    )),
    update_by='admin', update_time=NOW()
WHERE config_key='craftsman_academy'
  AND del_flag='0'
  AND JSON_UNQUOTE(JSON_EXTRACT(content_json,'$.awardTitle'))='南京市总工会授牌资质'
  AND JSON_UNQUOTE(JSON_EXTRACT(content_json,'$.supportLevel'))='江苏省重点扶持名额'
  AND JSON_UNQUOTE(JSON_EXTRACT(content_json,'$.overview'))='南京工匠学院由南京市总工会授牌认定，2026 年入选江苏省重点扶持名额。依托建策科技实训基地与师资体系，面向全市工会职工开展网络运维、Linux 系统、云计算与 AI 应用实战赋能。'
  AND JSON_EXTRACT(content_json,'$.advantages')=JSON_ARRAY('官方认证授牌基地，面向南京市工会职工技能提升',
            '入选江苏省重点扶持计划，持续开展高质量发展数字化实训',
            '支持站内高清视频点播，并兼容小鹅通与百度网盘课件直达',
            '依托建策科技真机实验室，支撑工会与企业定制化现场实训');

UPDATE cms_banner SET subtitle='职工数字技能实训 · 精品视频课程',
    badge_text='南京工匠学院建设点 · 省总工会重点支持', update_by='admin', update_time=NOW()
WHERE id=2 AND jump_type='craftsman_intro' AND del_flag='0'
  AND subtitle='工业和工程数字技能赋能 · 精品视频课程' AND badge_text='市总工会授牌 · 省级重点扶持';

UPDATE cms_banner SET subtitle='认证培训 · 线下实训', update_by='admin', update_time=NOW()
WHERE id=3 AND jump_type='course_tab' AND del_flag='0' AND subtitle='近期排期明确 · 全真机实验环境';

UPDATE cms_banner course JOIN cms_banner product ON product.id=4
SET course.sort_order=3, product.sort_order=4, course.update_by='admin', product.update_by='admin',
    course.update_time=NOW(), product.update_time=NOW()
WHERE course.id=3 AND course.jump_type='course_tab' AND product.jump_type='product_tab'
  AND course.del_flag='0' AND product.del_flag='0' AND course.sort_order=4 AND product.sort_order=3
  AND course.image_url='/profile/banner/course.jpg' AND product.image_url='/profile/banner/product.jpg';
-- 示例库仅在两门示范课仍为原来的反向排序时对调位置。
UPDATE biz_course h JOIN biz_course r ON r.id=6
SET h.sort_order=1, r.sort_order=3, h.update_by='admin', r.update_by='admin',
    h.update_time=NOW(), r.update_time=NOW()
WHERE h.id=1 AND h.name='H3CNE 认证培训' AND r.name='红帽 RHCE 认证培训'
  AND h.sort_order=3 AND r.sort_order=1 AND h.is_home_recommend=1 AND r.is_home_recommend=1
  AND h.status='1' AND r.status='1' AND h.del_flag='0' AND r.del_flag='0';
COMMIT;
