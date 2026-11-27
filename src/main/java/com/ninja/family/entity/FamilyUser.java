package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/** 本地登录账号（开发自测用）。生产环境的管理员账号由服务平台分发，本表仅存本地种子。 */
@Data
@TableName("t_family_user")
public class FamilyUser {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private String account;
    @TableField("password_hash")
    private String passwordHash;
    private String name;
    private String role;
    @TableField("member_id")
    private String memberId;
    private String status;
    @TableField("last_login")
    private LocalDateTime lastLogin;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
