-- 扣分与申诉功能迁移（2026-11-27）
-- 作用：新增减分项配置表与扣分/申诉记录表；不改动现有加分申请链路。
USE ninja3_family;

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
