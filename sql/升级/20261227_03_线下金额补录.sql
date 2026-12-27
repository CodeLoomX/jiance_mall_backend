-- 先升级约束，再部署服务。用状态区分未登记与真实收款，保留原有联系人和订单项目校验。
-- 仅匹配旧版建表脚本自动命名的金额与联系人联合约束。
SET @old_receipt_check=(
  SELECT t.constraint_name FROM information_schema.table_constraints t
  JOIN information_schema.check_constraints c USING(constraint_schema,constraint_name)
  WHERE t.constraint_schema=DATABASE() AND t.table_name='trade_order' AND t.constraint_type='CHECK'
  AND REGEXP_REPLACE(LOWER(REPLACE(c.check_clause,CHAR(92 USING utf8mb4),'')),'[() `]','') IN (
    CONCAT('amount_fen>0andstudent_phone<>',QUOTE(''),'andstudent_name<>',QUOTE('')),
    CONCAT('amount_fen>0andstudent_phone<>_utf8mb4',QUOTE(''),'andstudent_name<>_utf8mb4',QUOTE(''))
  )
);
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.table_constraints
  WHERE constraint_schema=DATABASE() AND table_name='trade_order' AND constraint_type='CHECK'
    AND constraint_name='chk_order_receipt'), 'SELECT 1',
  CONCAT('ALTER TABLE trade_order DROP CHECK `',REPLACE(@old_receipt_check,'`','``'),'`,
    ADD CONSTRAINT chk_order_receipt CHECK (
      student_phone<>'''' AND student_name<>'''' AND (
        (amount_fen>0 AND pay_status<>''unrecorded'')
        OR (pay_method=''offline'' AND amount_fen=0 AND paid_fen=0 AND pay_time IS NULL AND (
          (pay_status=''unrecorded'' AND order_status IN (''pending_schedule'',''pending_confirm'',''pending_delivery'',''scheduled'',''completed''))
          OR (pay_status=''voided'' AND order_status=''voided'')
        ))
      )
    )'));
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
