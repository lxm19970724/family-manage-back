package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/** 家族成员。UID(account) 为业务唯一键，字符串防精度丢失。 */
@Data
@TableName(value = "t_member", autoResultMap = true)
public class Member {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private String account;
    private String name;
    @TableField("name_display")
    private String nameDisplay;
    private String role;
    private String job;
    private Integer level;
    private String title;
    private Integer points;
    private Integer frozen;
    private String status;
    private LocalDate joinDate;
    @TableField("last_active")
    private String lastActive;
    private String team;
    private Boolean captain;
    private String province;
    private String city;
    private String district;
    @TableField("account_status")
    private String accountStatus;
    @TableField("last_login")
    private String lastLogin;
    @TableField("challenge_count")
    private Integer challengeCount;
    /** 逐字段来源标注 excel/synthetic */
    @TableField(value = "source_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private Map<String, String> source;
}
