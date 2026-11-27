-- 清理测试数据：只删除联调/测试产生的记录，保留种子演示数据
-- 执行前备份：backup/db/pre_clean_20261124_174407.sql

START TRANSACTION;

-- 1. 家族库：删除测试导入产生的成员
DELETE FROM ninja3_family.t_member
WHERE id IN ('M63594', 'M63596', 'M63599', 'M63601', 'M63604', 'M63606');

-- 2. 家族库：删除测试产生的变动记录、导入记录、结算幂等与积分流水
DELETE FROM ninja3_family.t_change_record;
DELETE FROM ninja3_family.t_import_record;
DELETE FROM ninja3_family.t_settled_week;
DELETE FROM ninja3_family.t_point_ledger;

-- 3. 家族库：删除登录测试时 JIT 开通的本地管理员账号
DELETE FROM ninja3_family.t_family_user WHERE account = 'admin1@jumengzhe';

-- 4. 家族库：恢复 M001 被测试导入清空的种子字段
UPDATE ninja3_family.t_member
SET points = 100,
    frozen = 0,
    status = 'active',
    join_date = '2025-01-08',
    last_active = NULL,
    team = 'T1',
    captain = 1,
    province = '上海市',
    city = '上海市',
    district = '浦东新区',
    account_status = 'active',
    last_login = NULL,
    challenge_count = 20,
    source_json = JSON_OBJECT('name', 'excel', 'role', 'synthetic', 'account', 'excel')
WHERE id = 'M001';

-- 5. 家族库：恢复 M002 被测试导入清空的种子字段
UPDATE ninja3_family.t_member
SET points = 137,
    frozen = 0,
    status = 'active',
    join_date = '2025-01-09',
    last_active = NULL,
    team = 'T2',
    captain = 0,
    province = '广东省',
    city = '深圳市',
    district = '南山区',
    account_status = 'active',
    last_login = NULL,
    challenge_count = 33,
    source_json = JSON_OBJECT('name', 'excel', 'role', 'synthetic', 'account', 'excel')
WHERE id = 'M002';

-- 6. 家族库：撤销 W46 结算测试给 M003-M092 增加的积分（按排名档位还原）
UPDATE ninja3_family.t_member
SET points = points - CASE
    WHEN CAST(SUBSTRING(id, 2) AS UNSIGNED) BETWEEN 3 AND 10 THEN 50
    WHEN CAST(SUBSTRING(id, 2) AS UNSIGNED) BETWEEN 11 AND 30 THEN 30
    WHEN CAST(SUBSTRING(id, 2) AS UNSIGNED) BETWEEN 31 AND 60 THEN 15
    WHEN CAST(SUBSTRING(id, 2) AS UNSIGNED) BETWEEN 61 AND 92 THEN 10
    ELSE 0
END
WHERE id REGEXP '^M[0-9]{3}$'
  AND CAST(SUBSTRING(id, 2) AS UNSIGNED) BETWEEN 3 AND 92;

-- 7. 平台库：删除测试租户与测试分发账号
DELETE FROM dream_gatherer_service_platform.tenant_admin WHERE id IN (5, 6);
DELETE FROM dream_gatherer_service_platform.tenant WHERE id IN ('T016944', 'T615432');

-- 8. 平台库：删除测试产生的登录审计与操作日志（保留 id 1-3 的初始种子）
DELETE FROM dream_gatherer_service_platform.login_audit WHERE id >= 4;
DELETE FROM dream_gatherer_service_platform.operation_log WHERE id >= 4;

COMMIT;
