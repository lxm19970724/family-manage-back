-- 家族设置：新增家族头像字段；家族编号复用 short_name，无需新增列。
ALTER TABLE t_tenant ADD COLUMN avatar VARCHAR(512) NULL COMMENT '家族头像地址' AFTER leader;
