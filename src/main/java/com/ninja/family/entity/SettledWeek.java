package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/** 战报结算幂等表：tenant_id + week 唯一 */
@Data
@TableName("t_settled_week")
public class SettledWeek {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private String week;
    @TableField("settled_at")
    private LocalDateTime settledAt;
    private String operator;
    @TableField("granted_count")
    private Integer grantedCount;
}
