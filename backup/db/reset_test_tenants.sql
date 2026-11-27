-- 清除截图中的测试租户数据，并让后端重启后自动重建 T001 种子数据
-- 执行前已备份：backup/db/pre_reset_20261124_204540.sql

-- 家族库：删除两个测试租户 + 原种子租户的全部业务数据（重启后由 DataSeeder 重建 T001）
DELETE FROM ninja3_family.t_abyss_report   WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_announcement    WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_audit_record    WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_change_record   WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_family_user     WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_import_record   WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_member          WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_moment          WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_point_ledger    WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_point_rule      WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_redemption      WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_reward_item     WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_settled_week    WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_tenant_config   WHERE tenant_id IN ('T001','T615432','T952711');
DELETE FROM ninja3_family.t_tenant          WHERE id IN ('T001','T615432','T952711');

-- 平台库：只清测试租户及测试分发账号，保留 T001/T002/T003 种子租户
DELETE FROM dream_gatherer_service_platform.tenant_admin  WHERE tenant_id = 'T952711' OR account IN ('admin1@jumengzhe','admin@jumengzhe');
DELETE FROM dream_gatherer_service_platform.operation_log WHERE actor LIKE '%jumengzhe%' OR target LIKE '%测试%';
DELETE FROM dream_gatherer_service_platform.tenant        WHERE id = 'T952711';
