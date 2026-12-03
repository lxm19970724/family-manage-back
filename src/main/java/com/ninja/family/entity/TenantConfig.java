package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.util.List;

/**
 * 家族级配置：队伍、权限（积分角色、分发账号）。
 * 与前端 settings 页对齐。权限实时读取，不固化在 JWT。
 */
@Data
@TableName(value = "t_tenant_config", autoResultMap = true)
public class TenantConfig {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField(value = "teams_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<Team> teams;
    /** 允许接触积分/兑换的管理角色 */
    @TableField(value = "point_roles_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<String> pointRoles;
    /** 平台分发的管理账号，一律不授予积分/兑换权限 */
    @TableField(value = "distributed_accounts_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<String> distributedAccounts;
    /** 家族统一阈值：出勤请假 / 战报统计 / 成员队伍 / 积分奖励 */
    @TableField(value = "thresholds_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private Thresholds thresholds;

    @Data
    public static class Team {
        private String id;
        private String name;
        private String note;
    }

    /**
     * 家族可配置阈值。所有字段都有兜底值，保持与改造前行为一致。
     * 0 / null 有特殊语义的字段在 filled() 中按业务含义归一化。
     */
    @Data
    public static class Thresholds {
        /** 每周最多请假次数：单周请假超过该次数即预警，0 = 不允许请假（请假即预警） */
        private Integer weeklyLeaveLimit = 1;
        /** 月度请假自动扣分线：本月请假达到该次数扣分 */
        private Integer monthlyLeaveLimit = 2;
        /** 混三挑战次数上限：挑战次数低于该值计为请假，0 = 不启用 */
        private Integer lowChallenge = 15;
        /** 混三挑战次数下限：低于此次数视为未参与 */
        private Integer mixed3MinChallenges = 3;
        /** 危险预警追加次数：月度请假达到「扣分线 + 该值」标为 danger */
        private Integer dangerExtraLeaves = 2;
        /** 最低伤害：战报达标判定线，低于该值视为未达标 */
        private Long damageFloor = 50_000_000L;
        /** 每队人数上限（含队长） */
        private Integer teamSizeLimit = 10;
        /** 家族成员上限（仍受套餐席位硬限制） */
        private Integer memberLimit = 100;
        /** 副族长名额，0 = 不限 */
        private Integer viceLimit = 2;
        /** 长老名额，0 = 不限 */
        private Integer elderLimit = 4;
        /** 请假达标扣除分值（正数） */
        private Integer missedPenalty = 20;
        /** 全勤加分要求本月达标次数 */
        private Integer qualifiedTimes = 4;
        /** 全勤达标奖励分 */
        private Integer qualifiedBonus = 15;

        /** 旧数据缺字段 / 非法值时统一兜底，保证行为与改造前一致。 */
        public Thresholds filled() {
            weeklyLeaveLimit = clamp(weeklyLeaveLimit, 0, 20, 1);
            monthlyLeaveLimit = clamp(monthlyLeaveLimit, 1, 31, 2);
            lowChallenge = clamp(lowChallenge, 0, 100, 15);
            mixed3MinChallenges = clamp(mixed3MinChallenges, 0, 100, 3);
            dangerExtraLeaves = clamp(dangerExtraLeaves, 1, 31, 2);
            if (damageFloor == null || damageFloor < 0) damageFloor = 50_000_000L;
            teamSizeLimit = clamp(teamSizeLimit, 1, 100, 10);
            memberLimit = clamp(memberLimit, 1, 500, 100);
            viceLimit = clamp(viceLimit, 0, 50, 2);
            elderLimit = clamp(elderLimit, 0, 50, 4);
            missedPenalty = clamp(missedPenalty, 0, 1000, 20);
            qualifiedTimes = clamp(qualifiedTimes, 1, 31, 4);
            qualifiedBonus = clamp(qualifiedBonus, 0, 1000, 15);
            return this;
        }

        private static int clamp(Integer value, int min, int max, int fallback) {
            if (value == null || value < min || value > max) return fallback;
            return value;
        }
    }
}
