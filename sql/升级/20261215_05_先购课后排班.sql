-- 先升级数据库，再更新服务端和两个客户端。保留全部原订单、班期和占位。
-- MySQL 自动生成的约束名以实际表为准。一次 ALTER 替换旧约束，保留独立的金额校验。
SET @old_check=(
 SELECT t.constraint_name FROM information_schema.table_constraints t
 JOIN information_schema.check_constraints c USING(constraint_schema,constraint_name)
 WHERE t.constraint_schema=DATABASE() AND t.table_name='trade_order' AND t.constraint_type='CHECK'
 AND LOWER(REPLACE(c.check_clause,'`','')) LIKE '%schedule_id is not null%'
 AND LOWER(c.check_clause) LIKE '%biz_type%' AND LOWER(c.check_clause) LIKE '%product_id%'
 AND t.constraint_name <> 'chk_order_item'
);
SET @ddl=IF(@old_check IS NULL, 'SELECT 1',
 CONCAT('ALTER TABLE trade_order DROP CHECK `',@old_check,'`, ADD CONSTRAINT chk_order_item CHECK (
   (biz_type=''course'' AND course_id IS NOT NULL AND product_id IS NULL
      AND (schedule_id IS NOT NULL OR (seat_status=''none'' AND order_status IN (''pending_schedule'',''refunded'',''voided'',''closed''))))
   OR (biz_type=''product'' AND course_id IS NULL AND schedule_id IS NULL AND product_id IS NOT NULL)
 )'));
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 普通班级从已购订单选人。原有课程字段供旧班期及补录原始名单使用。
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE()
 AND table_name='biz_course_schedule' AND column_name='course_id' AND is_nullable='NO'),
 'ALTER TABLE biz_course_schedule MODIFY course_id BIGINT NULL COMMENT ''原班期所属课程，独立组班为空''','SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 旧订单保留原班期。只有教务分配的订单可以移回待排班。
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE()
 AND table_name='trade_order' AND column_name='assigned_at'), 'SELECT 1',
 'ALTER TABLE trade_order ADD COLUMN assigned_at DATETIME NULL COMMENT ''本次教务排班时间''');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
