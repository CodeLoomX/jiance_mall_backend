-- 仅调整仍在使用原名称的业务菜单，保留自定义名称、路由和授权。
SET NAMES utf8mb4;
START TRANSACTION;

UPDATE sys_menu SET menu_name='首页轮播' WHERE menu_id=2501 AND component='content/banner' AND menu_name='滚动栏管理';
UPDATE sys_menu SET menu_name='首页公告' WHERE menu_id=2521 AND component='content/notice' AND menu_name='公告管理';
UPDATE sys_menu SET menu_name='图片素材' WHERE menu_id=2541 AND component='content/gallery' AND menu_name='图库';
UPDATE sys_menu SET menu_name='认证类别' WHERE menu_id=2001 AND component='course/category' AND menu_name='认证类别管理';
UPDATE sys_menu SET menu_name='认证课程' WHERE menu_id=2011 AND component='course/index' AND menu_name='认证课程管理';
UPDATE sys_menu SET menu_name='产品商城' WHERE menu_id=2031 AND component='product/index' AND menu_name='产品商城管理';
UPDATE sys_menu SET menu_name='客户服务' WHERE menu_id=2100 AND parent_id=0 AND path='trade' AND menu_name='客户与订单';
UPDATE sys_menu SET menu_name='订单跟进' WHERE menu_id=2101 AND component='order/index' AND menu_name='订单与联系';
UPDATE sys_menu SET menu_name='客户档案' WHERE menu_id=2121 AND component='customer/index' AND menu_name='客户管理';

COMMIT;
