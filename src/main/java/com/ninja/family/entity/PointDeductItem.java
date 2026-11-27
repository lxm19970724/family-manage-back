package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 减分项配置：由家族管理端维护，管理员登记扣分时使用（成员不可自行申请） */
@Data
@TableName("t_point_deduct_item")
public class PointDeductItem {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    /** 减分项名称 */
    private String name;
    /** 说明 */
    private String description;
    /** 每项扣分分值，存正数，展示为 -N 分 */
    private Integer points;
    /** on=启用，off=停用 */
    private String status;
    /** 排序，越小越靠前 */
    @TableField("sort_order")
    private Integer sortOrder;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
