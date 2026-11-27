-- 兑换权限默认对家族管理角色开放：族长/副族长/长老默认可见审批管理中的「兑换申请」。
-- 仅补齐空配置，不覆盖家族设置里已显式保存过的选择。
UPDATE t_tenant_config
SET point_roles_json = JSON_ARRAY('leader', 'vice', 'elder')
WHERE point_roles_json IS NULL OR JSON_LENGTH(point_roles_json) = 0;
