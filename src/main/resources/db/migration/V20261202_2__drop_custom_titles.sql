-- 移除自定义称号模块：删除 t_tenant_config.titles_json 字段并修正表注释
-- 幂等：MySQL 不支持 DROP COLUMN IF EXISTS，用 information_schema 动态判断。
SET NAMES utf8mb4;

SET @has_titles = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_tenant_config' AND COLUMN_NAME = 'titles_json'
);
SET @ddl = IF(@has_titles > 0,
  'ALTER TABLE t_tenant_config DROP COLUMN titles_json',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

ALTER TABLE t_tenant_config COMMENT = '家族级配置（队伍/权限）';
