package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/** 加分项配置：由家族管理端维护，成员申请加分时从中选择 */
@Data
@TableName("t_point_apply_item")
public class PointApplyItem {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    /** 加分项名称 */
    private String name;
    /** 说明 */
    private String description;
    /** 每项加分值（正整数） */
    private Integer points;
    /** on=启用，off=停用 */
    private String status;
    /** 排序，越小越靠前 */
    @TableField("sort_order")
    private Integer sortOrder;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
