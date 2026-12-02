-- 家族管理系统业务域数据库（身份与订阅真值在服务平台，本库仅存快照）
CREATE DATABASE IF NOT EXISTS ninja3_family DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ninja3_family;

CREATE TABLE IF NOT EXISTS t_tenant (
  id VARCHAR(64) NOT NULL,
  name VARCHAR(128), short_name VARCHAR(64), server VARCHAR(64),
  level INT, leader VARCHAR(64), avatar MEDIUMTEXT, cap INT,
  registration_region VARCHAR(64), founded DATE, motto VARCHAR(255), created_at DATETIME,
  plan VARCHAR(32), seats INT, expire_at DATE, status VARCHAR(16),
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='家族（租户）基础信息';

CREATE TABLE IF NOT EXISTS t_family_user (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL,
  account VARCHAR(64) NOT NULL, password_hash VARCHAR(255) NOT NULL,
  name VARCHAR(64), role VARCHAR(16), member_id VARCHAR(64), status VARCHAR(16),
  last_login DATETIME, created_at DATETIME,
  PRIMARY KEY (id), UNIQUE KEY uk_user_account (account), KEY idx_user_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='本地登录账号（开发自测；生产管理员账号由平台分发）';

CREATE TABLE IF NOT EXISTS t_member (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL,
  account VARCHAR(64) NOT NULL, name VARCHAR(128), name_display VARCHAR(128),
  role VARCHAR(16), job VARCHAR(64), level INT, title VARCHAR(64),
  points INT DEFAULT 0, frozen INT DEFAULT 0, status VARCHAR(16),
  join_date DATE, last_active VARCHAR(32), team VARCHAR(32), captain TINYINT DEFAULT 0,
  province VARCHAR(32), city VARCHAR(32), district VARCHAR(32),
  region_code VARCHAR(6) COMMENT '所在区县6位码，用于地区下钻聚合',
  account_status VARCHAR(16), last_login VARCHAR(32), challenge_count INT DEFAULT 0,
  avatar VARCHAR(512) COMMENT '成员头像：preset:N 默认预设 或 /api/files/avatars/... 上传图片',
  source_json JSON,
  PRIMARY KEY (id), KEY idx_member_tenant (tenant_id), UNIQUE KEY uk_member_tenant_account (tenant_id, account)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='家族成员';

CREATE TABLE IF NOT EXISTS t_tenant_config (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL,
  teams_json JSON, point_roles_json JSON, distributed_accounts_json JSON,
  PRIMARY KEY (id), KEY idx_cfg_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='家族级配置（队伍/权限）';

-- 行政区元数据：轻量、全量可缓存，支撑省/市/区三级下钻
CREATE TABLE IF NOT EXISTS t_geo_region (
  adcode VARCHAR(6) NOT NULL COMMENT '6位行政区划码',
  parent_adcode VARCHAR(6) NOT NULL COMMENT '父级adcode，国家级为100000',
  level TINYINT NOT NULL COMMENT '1省 2市 3区县',
  name VARCHAR(64) NOT NULL,
  short_name VARCHAR(64),
  center JSON COMMENT '[lng,lat] 标注点',
  centroid JSON COMMENT '[lng,lat] 几何中心',
  enabled TINYINT NOT NULL DEFAULT 1,
  PRIMARY KEY (adcode), KEY idx_geo_parent (parent_adcode), KEY idx_geo_level (level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全国行政区元数据（GeoJSON 下钻用）';

-- 行政区几何：按 adcode 存本级下级要素切片，按需读取
CREATE TABLE IF NOT EXISTS t_geo_geometry (
  adcode VARCHAR(6) NOT NULL,
  name VARCHAR(64),
  geojson JSON NOT NULL COMMENT 'FeatureCollection 切片',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (adcode)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行政区 GeoJSON 边界切片';

CREATE TABLE IF NOT EXISTS t_change_record (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, time DATETIME,
  member_id VARCHAR(64), name VARCHAR(128), type VARCHAR(16), description VARCHAR(255), source VARCHAR(32), operator VARCHAR(64),
  PRIMARY KEY (id), KEY idx_chg_tenant_time (tenant_id, time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成员变动记录';

CREATE TABLE IF NOT EXISTS t_import_record (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, type VARCHAR(16), file VARCHAR(255),
  row_count INT, ok_count INT, warn_count INT, err_count INT, time DATETIME, status VARCHAR(16),
  PRIMARY KEY (id), KEY idx_imp_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导入记录';

CREATE TABLE IF NOT EXISTS t_abyss_report (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, title VARCHAR(128), file VARCHAR(255),
  week VARCHAR(32), date VARCHAR(32), uploaded_at DATETIME, uploaded_by VARCHAR(64), rows_json JSON,
  PRIMARY KEY (id), KEY idx_abyss_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='深渊战报';

CREATE TABLE IF NOT EXISTS t_settled_week (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, week VARCHAR(32) NOT NULL,
  settled_at DATETIME, operator VARCHAR(64), granted_count INT,
  PRIMARY KEY (id), UNIQUE KEY uk_settled (tenant_id, week)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='战报结算幂等';

CREATE TABLE IF NOT EXISTS t_point_rule (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, name VARCHAR(128), description VARCHAR(255),
  type VARCHAR(16), cond VARCHAR(255), formula VARCHAR(255), points INT, cap INT, priority INT, enabled TINYINT, threshold INT,
  tiers_json JSON, over_json JSON,
  PRIMARY KEY (id), KEY idx_rule_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分规则（v2 结构化配置存于 over_json：specVersion=2 / triggerType / scope / conditions / action / idempotency）';

CREATE TABLE IF NOT EXISTS t_point_ledger (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, member_id VARCHAR(64), time DATETIME,
  amount INT, type VARCHAR(16), reason VARCHAR(255), operator VARCHAR(64),
  auto_key VARCHAR(128), auto_scope VARCHAR(64),
  PRIMARY KEY (id), KEY idx_ledger_tenant_time (tenant_id, time), KEY idx_ledger_member (member_id),
  KEY idx_ledger_auto_scope (tenant_id, auto_scope)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分流水';

CREATE TABLE IF NOT EXISTS t_point_apply_item (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, name VARCHAR(128), description VARCHAR(255),
  points INT, status VARCHAR(8) DEFAULT 'on', sort_order INT DEFAULT 0, created_at DATETIME,
  PRIMARY KEY (id), KEY idx_pai_tenant (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='加分项配置';

CREATE TABLE IF NOT EXISTS t_point_application (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, member_id VARCHAR(64), item_id VARCHAR(64),
  item_name VARCHAR(128), points INT, reason VARCHAR(255), attachments TEXT, status VARCHAR(16),
  applied_at DATETIME, reviewer VARCHAR(64), reviewed_at DATETIME,
  PRIMARY KEY (id), KEY idx_pa_tenant_status (tenant_id, status), KEY idx_pa_member (member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成员加分申请';

CREATE TABLE IF NOT EXISTS t_point_deduct_item (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, name VARCHAR(128), description VARCHAR(255),
  points INT, status VARCHAR(8) DEFAULT 'on', sort_order INT DEFAULT 0, created_at DATETIME,
  PRIMARY KEY (id), KEY idx_pdi_tenant (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='减分项配置（管理员扣分模板）';

CREATE TABLE IF NOT EXISTS t_point_deduction (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, member_id VARCHAR(64), item_id VARCHAR(64),
  item_name VARCHAR(128), points INT, reason VARCHAR(255), status VARCHAR(16), operator VARCHAR(64), created_at DATETIME,
  appeal_reason VARCHAR(255), appealed_at DATETIME, reviewer VARCHAR(64), reviewed_at DATETIME, review_note VARCHAR(255),
  PRIMARY KEY (id), KEY idx_pd_tenant_status (tenant_id, status), KEY idx_pd_member (member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员扣分记录与成员申诉';

CREATE TABLE IF NOT EXISTS t_reward_item (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, name VARCHAR(128), description VARCHAR(255),
  cost INT, stock INT, limit_count INT, status VARCHAR(8), glyph VARCHAR(16), g1 VARCHAR(64), g2 VARCHAR(64),
  PRIMARY KEY (id), KEY idx_item_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='兑换商品';

CREATE TABLE IF NOT EXISTS t_redemption (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, member_id VARCHAR(64), item_id VARCHAR(32),
  item_name VARCHAR(128), cost INT, status VARCHAR(16), applied DATETIME, contact VARCHAR(128), note VARCHAR(255), reviewer VARCHAR(64),
  timeline_json JSON,
  PRIMARY KEY (id), KEY idx_red_tenant_status (tenant_id, status), KEY idx_red_member (member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='兑换单';

CREATE TABLE IF NOT EXISTS t_announcement (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, kind VARCHAR(16), title VARCHAR(128), content TEXT,
  image VARCHAR(255), pinned TINYINT DEFAULT 0, status VARCHAR(16), published_at DATETIME, publisher VARCHAR(64), auto TINYINT DEFAULT 0, tag VARCHAR(32),
  team_id VARCHAR(64) COMMENT '可见队伍ID（空=全家族）',
  PRIMARY KEY (id), KEY idx_ann_tenant (tenant_id), KEY idx_ann_team (team_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告与通知';

CREATE TABLE IF NOT EXISTS t_moment (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, member_id VARCHAR(64), content TEXT,
  images_json JSON, time DATETIME, likes INT DEFAULT 0, comments_json JSON,
  PRIMARY KEY (id), KEY idx_mom_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='家族动态';

CREATE TABLE IF NOT EXISTS t_audit_record (
  id VARCHAR(64) NOT NULL, tenant_id VARCHAR(64) NOT NULL, time DATETIME, who VARCHAR(64), role VARCHAR(16),
  action VARCHAR(128), target VARCHAR(128), ip VARCHAR(64),
  PRIMARY KEY (id), KEY idx_audit_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作审计';
