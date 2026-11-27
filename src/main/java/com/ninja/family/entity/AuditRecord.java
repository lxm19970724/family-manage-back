package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_audit_record")
public class AuditRecord {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private LocalDateTime time;
    private String who;
    private String role;
    private String action;
    private String target;
    private String ip;
}
