-- 深渊战报按文件名日期去重：自动积分流水记录来源报告日期，重复上传时回滚并重新触发
-- 幂等：MySQL 不支持 ADD COLUMN IF NOT EXISTS / ADD INDEX IF NOT EXISTS，用 information_schema 动态判断。
SET NAMES utf8mb4;

SET @has_auto_key = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_point_ledger' AND COLUMN_NAME = 'auto_key'
);
SET @ddl = IF(@has_auto_key = 0,
  'ALTER TABLE t_point_ledger ADD COLUMN auto_key VARCHAR(128) NULL COMMENT ''自动触发幂等键（战报日期覆盖时用于回滚）'' AFTER reason',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_auto_scope = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_point_ledger' AND COLUMN_NAME = 'auto_scope'
);
SET @ddl = IF(@has_auto_scope = 0,
  'ALTER TABLE t_point_ledger ADD COLUMN auto_scope VARCHAR(64) NULL COMMENT ''自动触发所属战报日期，如 RPT|2026-11-27'' AFTER auto_key',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_scope_index = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_point_ledger' AND INDEX_NAME = 'idx_ledger_auto_scope'
);
SET @ddl = IF(@has_scope_index = 0,
  'ALTER TABLE t_point_ledger ADD INDEX idx_ledger_auto_scope (tenant_id, auto_scope)',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
