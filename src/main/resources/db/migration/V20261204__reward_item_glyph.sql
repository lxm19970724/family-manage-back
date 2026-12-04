-- 兑换商品图标标识（v6 · 对齐《忍者必须死3》道具）
-- 【手动执行】本项目用 Spring Boot sql.init（非 Flyway），db/migration 下的 SQL 不会被自动执行，
-- 需手动导入。但小程序端 RewardIcon 已按商品名自动映射图标，此脚本仅为可选的数据规范化，
-- 不执行也不影响商城图标显示。
-- 历史商品 glyph 被写死为「新」，此处按商品名回填语义化图标标识与深靛渐变色，
-- 供小程序端 RewardIcon 渲染。未命中的商品保留原 glyph，前端回退首字。
UPDATE t_reward_item SET glyph = 'monthcard', g1 = '#3A4A72', g2 = '#2F3A5E'
WHERE name LIKE '%大月卡%' OR name LIKE '%露月%';

UPDATE t_reward_item SET glyph = 'dragon', g1 = '#3A4A72', g2 = '#2F3A5E'
WHERE name LIKE '%神龙%';

UPDATE t_reward_item SET glyph = 'pass', g1 = '#3A4A72', g2 = '#2F3A5E'
WHERE name LIKE '%战令%' OR name LIKE '%通行证%';

UPDATE t_reward_item SET glyph = 'frame', g1 = '#3A4A72', g2 = '#2F3A5E'
WHERE name LIKE '%帧位%' OR name LIKE '%头像框%' OR name LIKE '%名片%';

UPDATE t_reward_item SET glyph = 'title', g1 = '#3A4A72', g2 = '#2F3A5E'
WHERE name LIKE '%称号%';

UPDATE t_reward_item SET glyph = 'gift', g1 = '#3A4A72', g2 = '#2F3A5E'
WHERE name LIKE '%礼包%' OR name LIKE '%宝箱%';
