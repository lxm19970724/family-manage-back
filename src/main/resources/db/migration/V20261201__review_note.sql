-- 审批驳回原因：加分申请、兑换单增加审核说明字段
ALTER TABLE t_point_application ADD COLUMN review_note VARCHAR(500) NULL COMMENT '审核说明/驳回原因' AFTER reviewed_at;
ALTER TABLE t_redemption ADD COLUMN review_note VARCHAR(500) NULL COMMENT '审核说明/驳回原因' AFTER reviewer;
