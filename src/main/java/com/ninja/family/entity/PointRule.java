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
    }
}
