-- 成员头像：每位家族用户可编辑自己的头像；空值 = 使用默认渐变头像
-- preset:N = 内置预设头像；/api/files/avatars/... = 上传图片
SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_member' AND COLUMN_NAME = 'avatar');
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE t_member ADD COLUMN avatar VARCHAR(512) NULL COMMENT ''成员头像（preset:N 或上传路径）'' AFTER challenge_count',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
