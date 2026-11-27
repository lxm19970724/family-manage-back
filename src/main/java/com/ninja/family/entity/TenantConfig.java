package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.util.List;

/**
 * 家族级配置：称号、队伍、权限（积分角色、分发账号）。
 * 与前端 settings 页对齐。权限实时读取，不固化在 JWT。
 */
@Data
@TableName(value = "t_tenant_config", autoResultMap = true)
public class TenantConfig {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField(value = "titles_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<Title> titles;
    @TableField(value = "teams_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<Team> teams;
    /** 允许接触积分/兑换的管理角色 */
    @TableField(value = "point_roles_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<String> pointRoles;
    /** 平台分发的管理账号，一律不授予积分/兑换权限 */
    @TableField(value = "distributed_accounts_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<String> distributedAccounts;

    @Data
    public static class Title {
        private String id;
        private String name;
        private String color;
        private String description;
    }

    @Data
    public static class Team {
        private String id;
        private String name;
        private String note;
    }
}
