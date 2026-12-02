-- 积分流水申诉：仅针对「管理员手动减分」流水，成员可填理由并上传凭证，管理端审核返还/驳回
ALTER TABLE t_point_ledger
    ADD COLUMN appeal_reason VARCHAR(500) NULL COMMENT '申诉理由' AFTER operator,
    ADD COLUMN appeal_attachments TEXT NULL COMMENT '申诉凭证图片 JSON 数组' AFTER appeal_reason,
    ADD COLUMN appeal_status VARCHAR(20) NOT NULL DEFAULT 'none' COMMENT 'none/appealed/approved/rejected' AFTER appeal_attachments,
    ADD COLUMN appealed_at DATETIME NULL COMMENT '申诉提交时间' AFTER appeal_status,
    ADD COLUMN appeal_reviewer VARCHAR(64) NULL COMMENT '申诉审核人' AFTER appealed_at,
    ADD COLUMN appeal_reviewed_at DATETIME NULL COMMENT '申诉审核时间' AFTER appeal_reviewer,
    ADD COLUMN appeal_review_note VARCHAR(500) NULL COMMENT '申诉审核说明/驳回原因' AFTER appeal_reviewed_at;
