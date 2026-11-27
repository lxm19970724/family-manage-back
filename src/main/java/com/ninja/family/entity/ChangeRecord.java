package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_change_record")
public class ChangeRecord {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private LocalDateTime time;
    @TableField("member_id")
    private String memberId;
    private String name;
    private String type;
    private String description;
    private String source;
    private String operator;
}
