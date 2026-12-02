-- 修复 ninja3_family 表注释乱码：用正确 UTF-8 中文重写表级 COMMENT。
-- 背景：这些表最初由 GBK 编码的客户端建库，中文 COMMENT 以 GBK 字节存入 utf8mb4 表，Navicat 按 UTF-8 解读即乱码。
-- 本脚本必须由 UTF-8 连接的客户端执行（Navicat 连接属性-高级-编码选 UTF-8，或 mysql 客户端 --default-character-set=utf8mb4）。
-- 重复执行安全（幂等），只改表注释，不动任何数据。
SET NAMES utf8mb4;
USE ninja3_family;

ALTER TABLE t_tenant COMMENT = '家族（租户）基础信息';
ALTER TABLE t_family_user COMMENT = '本地登录账号（开发自测；生产管理员账号由平台分发）';
ALTER TABLE t_member COMMENT = '家族成员';
ALTER TABLE t_tenant_config COMMENT = '家族级配置（称号/队伍/权限）';
ALTER TABLE t_geo_region COMMENT = '全国行政区元数据（GeoJSON 下钻用）';
ALTER TABLE t_geo_geometry COMMENT = '行政区 GeoJSON 边界切片';
ALTER TABLE t_change_record COMMENT = '成员变动记录';
ALTER TABLE t_import_record COMMENT = '导入记录';
ALTER TABLE t_abyss_report COMMENT = '深渊战报';
ALTER TABLE t_settled_week COMMENT = '战报结算幂等';
ALTER TABLE t_point_rule COMMENT = '积分规则';
ALTER TABLE t_point_ledger COMMENT = '积分流水';
ALTER TABLE t_point_apply_item COMMENT = '加分项配置';
ALTER TABLE t_point_application COMMENT = '成员加分申请';
ALTER TABLE t_point_deduct_item COMMENT = '减分项配置（管理员扣分模板）';
ALTER TABLE t_point_deduction COMMENT = '管理员扣分记录与成员申诉';
ALTER TABLE t_reward_item COMMENT = '兑换商品';
ALTER TABLE t_redemption COMMENT = '兑换单';
ALTER TABLE t_announcement COMMENT = '公告与通知';
ALTER TABLE t_moment COMMENT = '家族动态';
ALTER TABLE t_audit_record COMMENT = '操作审计';
