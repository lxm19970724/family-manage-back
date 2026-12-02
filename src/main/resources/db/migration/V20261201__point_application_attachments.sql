-- 加分申请附件：成员申请加分时可上传凭证图片（JSON 数组，存本站 /api/files/applications/ 路径）
SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_point_application' AND COLUMN_NAME = 'attachments');
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE t_point_application ADD COLUMN attachments TEXT NULL COMMENT ''申请附件图片URL列表(JSON数组)'' AFTER reason',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
