-- 动态模块关系化改造：点赞明细、评论明细独立成表，点赞人昵称落库。
-- 背景：旧 t_moment 用 likes 数字 + comments_json 存动态，点赞人名单不落库，
-- 导致「谁点的赞」只能靠前端 localStorage，跨设备不可见。
--
-- 幂等说明：CREATE TABLE IF NOT EXISTS；历史数据迁移用「目标表空且源表有数据」判断，
-- 重复执行不会重复导入。本脚本需由有 DDL 权限的账号执行（appuser 仅有 DML 权限）。
-- 执行前建议备份 t_moment：CREATE TABLE t_moment_bak_20261207 AS SELECT * FROM t_moment;

SET NAMES utf8mb4;
USE ninja3_family;

-- ---------------------------------------------------------------------------
-- 1. 点赞明细表：一条记录 = 某成员对某条动态的一次点赞；取消点赞即删记录。
--    member_name 存昵称快照，避免成员改昵称后历史点赞显示错乱。
--    likes 计数由后端在增删记录时同步维护在 t_moment.likes（列表页免联表）。
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_moment_like (
  id VARCHAR(64) NOT NULL COMMENT '点赞记录ID',
  tenant_id VARCHAR(64) NOT NULL COMMENT '租户ID',
  moment_id VARCHAR(64) NOT NULL COMMENT '动态ID',
  member_id VARCHAR(64) NOT NULL COMMENT '点赞人成员ID',
  member_name VARCHAR(64) NOT NULL DEFAULT '' COMMENT '点赞人昵称快照',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_like (moment_id, member_id) COMMENT '同一成员对同一动态只能赞一次',
  KEY idx_mom_like_tenant (tenant_id),
  KEY idx_mom_like_member (member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态点赞明细';

-- ---------------------------------------------------------------------------
-- 2. 评论明细表：一条记录 = 一条评论；替代旧 comments_json。
--    member_id 可为空（兼容历史 JSON 里只有 name 没有 id 的记录）。
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_moment_comment (
  id VARCHAR(64) NOT NULL COMMENT '评论ID',
  tenant_id VARCHAR(64) NOT NULL COMMENT '租户ID',
  moment_id VARCHAR(64) NOT NULL COMMENT '动态ID',
  member_id VARCHAR(64) DEFAULT NULL COMMENT '评论人成员ID（历史数据可能为空）',
  member_name VARCHAR(64) NOT NULL DEFAULT '成员' COMMENT '评论人昵称',
  content TEXT NOT NULL COMMENT '评论内容',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
  PRIMARY KEY (id),
  KEY idx_mom_cmt_tenant (tenant_id),
  KEY idx_mom_cmt_moment (moment_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态评论明细';

-- ---------------------------------------------------------------------------
-- 3. 历史数据迁移：把 t_moment.comments_json 拆进 t_moment_comment。
--    仅在评论表为空时执行，避免重复执行产生重复数据。
--    likes 数字保留在 t_moment.likes，无法还原点赞人故不生成点赞明细。
-- ---------------------------------------------------------------------------
SET @cmt_count = (SELECT COUNT(*) FROM t_moment_comment);
SET @has_json = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_moment' AND COLUMN_NAME = 'comments_json');

SET @sql = IF(@cmt_count = 0 AND @has_json > 0, '
  INSERT INTO t_moment_comment (id, tenant_id, moment_id, member_id, member_name, content, created_at)
  SELECT
    CONCAT(''MC'', LPAD(ROW_NUMBER() OVER (ORDER BY m.id, j.text), 8, ''0'')),
    m.tenant_id,
    m.id,
    NULL,
    COALESCE(j.name, ''成员''),
    j.text,
    COALESCE(m.time, NOW())
  FROM t_moment m
  CROSS JOIN JSON_TABLE(
    m.comments_json,
    ''$[*]'' COLUMNS (
      name VARCHAR(64) PATH ''$.name'' NULL ON EMPTY NULL ON ERROR,
      text TEXT       PATH ''$.text'' NULL ON EMPTY NULL ON ERROR
    )
  ) j
  WHERE m.comments_json IS NOT NULL AND JSON_LENGTH(m.comments_json) > 0
    AND j.text IS NOT NULL AND j.text <> ''''
', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 4. 校验：执行后可用以下语句确认结果
--    SELECT COUNT(*) FROM t_moment_like;
--    SELECT COUNT(*) FROM t_moment_comment;
--    SELECT id, likes, JSON_LENGTH(comments_json) FROM t_moment LIMIT 10;
-- ---------------------------------------------------------------------------
