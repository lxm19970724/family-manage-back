package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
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
    /** 所在区县 6 位行政区划码，用于地区下钻聚合 */
    @TableField("region_code")
    private String regionCode;
    @TableField("account_status")
    private String accountStatus;
    @TableField("last_login")
    private String lastLogin;
    @TableField("challenge_count")
    private Integer challengeCount;
    /** 成员头像：preset:N（内置预设）/api/files/avatars/...（上传），空=默认渐变头像 */
    private String avatar;
    /** 逐字段来源标注 excel/synthetic */
    @TableField(value = "source_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private Map<String, String> source;
}
