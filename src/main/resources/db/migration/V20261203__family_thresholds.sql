-- 家族统一阈值配置：出勤请假、战报统计、成员队伍、积分奖励
-- 与 t_tenant_config 已有的 teams/permissions 共用一张表，按 tenant_id 隔离
ALTER TABLE t_tenant_config
    ADD COLUMN thresholds_json JSON NULL COMMENT '家族统一阈值配置' AFTER distributed_accounts_json;
