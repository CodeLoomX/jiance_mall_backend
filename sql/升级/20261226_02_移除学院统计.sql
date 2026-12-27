-- 只清理学院介绍中的历史统计项，保留其他资料。
UPDATE cms_intro_config
SET content_json = JSON_REMOVE(content_json, '$.plannedCourseCount', '$.storageQuotaGb', '$.storageQuotaGB')
WHERE config_key = 'craftsman_academy'
  AND JSON_CONTAINS_PATH(content_json, 'one', '$.plannedCourseCount', '$.storageQuotaGb', '$.storageQuotaGB');
