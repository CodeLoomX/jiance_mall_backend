-- 执行 20261213_01 后，仅拆分已知默认文案。保留历史行、运营自填内容及更新时间。
SET NAMES utf8mb4;
UPDATE biz_course
SET delivery_desc = CASE WHEN delivery_desc = '线下实训 · 近期开班' THEN ''
                         ELSE SUBSTRING_INDEX(delivery_desc, ' · ', -1) END,
    update_time = update_time
WHERE del_flag = '0' AND teaching_mode = '线下实训'
  AND delivery_desc IN ('线下实训 · 近期开班', '线下实训 · 周末精讲', '线下实训 · 专家冲刺', '线下实训 · 全日制脱产');
