-- 家族头像改为 MEDIUMTEXT：兼容分发平台同步过来的 data:image base64 图片（varchar(512) 存不下）
-- 本地库已手动执行；此脚本供新库/重置库使用
ALTER TABLE t_tenant
  MODIFY COLUMN avatar MEDIUMTEXT NULL COMMENT '家族头像：URL/预设ID/data:image base64';
