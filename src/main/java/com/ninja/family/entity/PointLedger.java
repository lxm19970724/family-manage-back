package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "t_point_ledger", autoResultMap = true)
public class PointLedger {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("member_id")
    private String memberId;
    private LocalDateTime time;
    private Integer amount;
    private String type;
    private String reason;
    private String operator;
    /** 自动触发幂等键：同一战报日期重复上传时据此回滚旧自动积分 */
    @TableField("auto_key")
    private String autoKey;
    /** 自动触发所属战报日期，如 RPT|2026-11-27 */
    @TableField("auto_scope")
    private String autoScope;
    /** 展示用：操作人昵称（由 service 按账号回填，不落库） */
    @TableField(exist = false)
    private String operatorName;
    /** 展示用：操作人家族角色，如族长/副族长/长老（不落库） */
    @TableField(exist = false)
    private String operatorRole;
    /** 展示用：流水所属成员昵称（管理端申诉列表用，不落库） */
    @TableField(exist = false)
    private String memberName;
    /** 展示用：命中的规则ID；v2 规则写入时编码进 autoKey，查询时回填（不落库） */
    @TableField(exist = false)
    private String ruleId;

    /** 手动减分申诉：成员填写的理由 */
    @TableField("appeal_reason")
    private String appealReason;
    /** 申诉凭证图片（本站 /api/files/applications/ 路径，JSON 数组落库） */
    @TableField(value = "appeal_attachments", typeHandler = JacksonTypeHandler.class)
    private List<String> appealAttachments;
    /** none / appealed / approved / rejected */
    @TableField("appeal_status")
    private String appealStatus;
    @TableField("appealed_at")
    private LocalDateTime appealedAt;
    @TableField("appeal_reviewer")
    private String appealReviewer;
    @TableField("appeal_reviewed_at")
    private LocalDateTime appealReviewedAt;
    @TableField("appeal_review_note")
    private String appealReviewNote;
}
