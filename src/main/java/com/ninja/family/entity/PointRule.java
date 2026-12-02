package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.util.List;

@Data
@TableName(value = "t_point_rule", autoResultMap = true)
public class PointRule {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private String name;
    private String description;
    private String type;
    private String cond;
    private String formula;
    private Integer points;
    private Integer cap;
    private Integer priority;
    private Boolean enabled;
    private Integer threshold;
    @TableField(value = "tiers_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<Tier> tiers;
    @TableField(value = "over_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private OverRule over;

    @Data
    public static class Tier {
        private Integer from;
        private Integer to;
        private Integer points;
    }

    @Data
    public static class OverRule {
        private Integer rank;
        private Integer minChallenges;
        private Integer points;
        /** 自动触发方式：upload=每次上传战报按优先级匹配；monthEnd=本月最后周五战报上传后按达标次数奖励；空=不自动触发 */
        private String trigger;
        /** monthEnd：单次伤害达标线（伤害 >= 该值记一次达标） */
        private Long damageFloor;
        /** monthEnd：本月需达标次数（如每周五一次，一个月约 4 次） */
        private Integer qualifiedTimes;
        /** monthEnd：达标奖励分（负数即减分） */
        private Integer bonus;
        /** monthEndAbsent：本月请假（未参与 + 混三）次数达到该值即扣分 */
        private Integer missedTimes;
        /** monthEndAbsent：请假达标时扣除的分值（填写正数，实际扣 -分值） */
        private Integer missedPenalty;
        /** monthEndAbsent：混三判定——单次挑战次数低于该值即计入请假；<=0 表示不启用混三判定 */
        private Integer lowChallenge;
        /** upload：伤害门槛匹配方向。true=伤害低于门槛时命中（低伤害扣分）；默认 false=伤害>=门槛时命中 */
        private Boolean damageBelow;

        // ---- v2 结构化规则模型（存于同一 over_json 列，无需 DDL） ----
        /** 模型版本；空或 1 = 旧模型（按 trigger 分支），2 = 结构化模型 */
        private Integer specVersion;
        /** 触发类型：MANUAL_BATCH / MANUAL_MEMBER / ON_UPLOAD / ON_MONTH_END */
        private String triggerType;
        /** 作用范围：ABYSS_ROW / ALL_MEMBERS / SPECIFIED_MEMBERS */
        private String scope;
        /** 条件组合：AND（默认）/ OR */
        private String conditionJoin;
        /** 条件列表 */
        private List<Condition> conditions;
        /** 执行动作 */
        private Action action;
        /** 幂等粒度：PER_REPORT / PER_MONTH / NONE */
        private String idempotency;
        /** SPECIFIED_MEMBERS 时指定的成员 UID 列表 */
        private List<String> memberIds;
        /** 生效区间（yyyy-MM-dd，含端点，空=不限） */
        private String validFrom;
        private String validUntil;
        /** qualifiedMonth 条件的单次伤害达标线（与 monthEnd 的 damageFloor 同义，v2 用此字段） */
        private Long qualifiedFloor;

        @Data
        public static class Condition {
            /** rank / damage / challenges / attendanceMonth / leaveMonth / role / status / points */
            private String field;
            /** gte / lte / gt / lt / eq / ne / between / in */
            private String op;
            private Object value;
            /** between 的上界 */
            private Object value2;
        }

        @Data
        public static class Action {
            /** FIXED / TIER / FORMULA */
            private String mode;
            private Integer points;
            private List<PointRule.Tier> tiers;
            /** 简单表达式，如 damage/1000000；仅白名单字段与四则运算 */
            private String formula;
            /** 单次分值上限（绝对值），空=不限 */
            private Integer cap;
        }
    }
}
