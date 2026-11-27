package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/** 成员加分申请：pending -> approved / rejected；审批通过由管理端发放积分 */
@Data
@TableName("t_point_application")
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
    /** pending / approved / rejected */
    private String status;
    @TableField("applied_at")
    private LocalDateTime appliedAt;
    private String reviewer;
    @TableField("reviewed_at")
    private LocalDateTime reviewedAt;
}
