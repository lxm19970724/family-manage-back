package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/** 成员加分申请：pending -> approved / rejected；审批通过由管理端发放积分 */
@Data
@TableName(value = "t_point_application", autoResultMap = true)
public class PointApplication {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("member_id")
    private String memberId;
    @TableField("item_id")
    private String itemId;
    @TableField("item_name")
    private String itemName;
    /** 申请时锁定加分值（后续改配置不影响在途申请） */
    private Integer points;
    /** 成员填写的理由/说明 */
    private String reason;
    /** 申请附件图片（本站 /api/files/applications/ 路径，JSON 数组落库） */
    @TableField(value = "attachments", typeHandler = JacksonTypeHandler.class)
    private List<String> attachments;
    /** pending / approved / rejected */
    private String status;
    @TableField("applied_at")
    private LocalDateTime appliedAt;
    private String reviewer;
    @TableField("reviewed_at")
    private LocalDateTime reviewedAt;
    /** 审核说明/驳回原因 */
    @TableField("review_note")
    private String reviewNote;
}
