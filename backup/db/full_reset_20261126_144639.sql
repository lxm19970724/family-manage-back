-- 全库清理：清空所有开发测试数据，从头测试新建租户流程
-- 时间：2026-11-26 14:46
-- 保留：
--   dream_gatherer_service_platform.platform_user  （租户端/平台端管理员账号 admin@jumengzhe）
--   dream_gatherer_service_platform.platform_plan  （系统固定标准价 6800，非测试数据，缺失会导致新建租户页报错）
-- 清空：其余全部业务表 + 家族库全部表

SET FOREIGN_KEY_CHECKS = 0;

-- ========== 平台库 ==========
DELETE FROM dream_gatherer_service_platform.tenant_admin;          -- 租户分发账号
DELETE FROM dream_gatherer_service_platform.price_request;         -- 成交价申请
DELETE FROM dream_gatherer_service_platform.renewal_record;        -- 续费记录
DELETE FROM dream_gatherer_service_platform.tenant;                -- 租户
DELETE FROM dream_gatherer_service_platform.operation_log;         -- 操作日志
DELETE FROM dream_gatherer_service_platform.login_audit;           -- 登录审计
DELETE FROM dream_gatherer_service_platform.tenant_bak_20261125;   -- 历史备份临时表

-- ========== 家族库 ==========
DELETE FROM ninja3_family.t_change_record;
DELETE FROM ninja3_family.t_import_record;
DELETE FROM ninja3_family.t_abyss_report;
DELETE FROM ninja3_family.t_settled_week;
DELETE FROM ninja3_family.t_point_rule;
DELETE FROM ninja3_family.t_point_ledger;
DELETE FROM ninja3_family.t_point_apply_item;
DELETE FROM ninja3_family.t_point_application;
DELETE FROM ninja3_family.t_reward_item;
DELETE FROM ninja3_family.t_redemption;
DELETE FROM ninja3_family.t_announcement;
DELETE FROM ninja3_family.t_moment;
DELETE FROM ninja3_family.t_audit_record;
DELETE FROM ninja3_family.t_family_user;
DELETE FROM ninja3_family.t_member;
DELETE FROM ninja3_family.t_tenant_config;
DELETE FROM ninja3_family.t_tenant;

SET FOREIGN_KEY_CHECKS = 1;
