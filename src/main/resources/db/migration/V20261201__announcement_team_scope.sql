-- 深渊排班队长变动公告：增加「仅本队可见」范围字段
-- team_id 为空 = 全家族可见（历史公告 / 普通公告）；非空 = 仅该队成员与管理端可见
-- 幂等：information_schema 判断列是否存在后再 ALTER（MySQL 不支持 ADD COLUMN IF NOT EXISTS）
SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_announcement' AND COLUMN_NAME = 'team_id');
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE t_announcement ADD COLUMN team_id VARCHAR(64) NULL COMMENT ''可见队伍ID（空=全家族）'' AFTER tag, ADD KEY idx_ann_team (team_id)',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
