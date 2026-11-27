package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("t_reward_item")
public class RewardItem {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private String name;
    private String description;
    private Integer cost;
    private Integer stock;
    private Integer limitCount;
    private String status;
    private String glyph;
    private String g1;
    private String g2;
}
