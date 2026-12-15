INSERT INTO biz_product(source_key,name,category,home_tag,sub_label,icon_type,intro,price_label,advisor_name,advisor_phone,advisor_wechat,specs,shortcut,is_home_recommend,sort_order,status)
SELECT 'p-cloud-pc','移动云电脑政企版','云产品','4核8G 云端办公','4核8G 云端办公 · 弹性扩容','monitor','支持多终端随时接入的企业级云桌面方案，弹性扩容、数据集中管控，适合政企与移动办公。','¥99/月起','','','','[{"name": "", "value": "4核8G / 8核16G 按需选配"}, {"name": "", "value": "支持电脑/平板/手机多端接入"}]',1,1,1,'1'
WHERE NOT EXISTS (SELECT 1 FROM biz_product WHERE source_key='p-cloud-pc');
INSERT INTO biz_product(source_key,name,category,home_tag,sub_label,icon_type,intro,price_label,advisor_name,advisor_phone,advisor_wechat,specs,shortcut,is_home_recommend,sort_order,status)
SELECT 'p-cloud-pc-pro','移动云电脑进阶版','云产品','8核16G 高性能','8核16G','cloudServer','高配 8核16G 弹性云桌面，满足研发编译、设计办公与多任务政企办公场景。','¥199/月起','','','','[{"name": "", "value": "8核16G 高性能独享算力"}, {"name": "", "value": "多端接入"}]',NULL,1,2,'1'
WHERE NOT EXISTS (SELECT 1 FROM biz_product WHERE source_key='p-cloud-pc-pro');
INSERT INTO biz_product(source_key,name,category,home_tag,sub_label,icon_type,intro,price_label,advisor_name,advisor_phone,advisor_wechat,specs,shortcut,is_home_recommend,sort_order,status)
SELECT 'p-token','AI Token 资源包','云产品','企业级算力额度','按需配置 · 顾问咨询','ai','面向企业 AI 应用与研发团队的合规 Token 资源包与接口接入服务，计费透明、稳定低延迟。','¥199起','','','','[{"name": "", "value": "多规格百万级 Token 阶梯套餐"}, {"name": "", "value": "提供企业发票与对公结算"}, {"name": "", "value": "技术顾问一对一协助对接"}]',2,1,3,'1'
WHERE NOT EXISTS (SELECT 1 FROM biz_product WHERE source_key='p-token');
INSERT INTO biz_product(source_key,name,category,home_tag,sub_label,icon_type,intro,price_label,advisor_name,advisor_phone,advisor_wechat,specs,shortcut,is_home_recommend,sort_order,status)
SELECT 'p-h3c-hw','IT网络设备采购','IT产品','正品保障 售后无忧','交换机、路由器、无线 AP','router','提供园区交换机、企业路由器、无线 AC/AP 全系列硬件供货与部署调试支持。','企业询价','','','','[{"name": "", "value": "支持项目清单快速核价"}, {"name": "", "value": "可搭配上门实施服务"}]',NULL,1,4,'1'
WHERE NOT EXISTS (SELECT 1 FROM biz_product WHERE source_key='p-h3c-hw');
INSERT INTO biz_product(source_key,name,category,home_tag,sub_label,icon_type,intro,price_label,advisor_name,advisor_phone,advisor_wechat,specs,shortcut,is_home_recommend,sort_order,status)
SELECT 'p-server','实训专用机架服务器','IT产品','按需定制 政企供货','按需定制 · 政企供货','cloudServer','适用于高校机房、认证培训实验室及企业虚拟化平台的标准机架服务器整机方案。','按需报价','','','','[{"name": "", "value": "CPU/内存/存储灵活定制"}, {"name": "", "value": "支持实验室整套拓扑交付"}, {"name": "", "value": "本地化售后响应"}]',NULL,0,5,'1'
WHERE NOT EXISTS (SELECT 1 FROM biz_product WHERE source_key='p-server');
