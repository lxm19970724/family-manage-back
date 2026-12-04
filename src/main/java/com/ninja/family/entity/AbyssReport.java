package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import java.time.LocalDateTime;

/** 深渊战报（整周一份，rows 以 JSON 存，与前端 AbyssReport 对齐） */
@Data
@TableName(value = "t_abyss_report", autoResultMap = true)
public class AbyssReport {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private String title;
    private String file;
    private String week;
    private String date;
    @TableField("uploaded_at")
    private LocalDateTime uploadedAt;
    @TableField("uploaded_by")
    private String uploadedBy;
    @TableField(value = "rows_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private java.util.List<AbyssRow> rows;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true) // 兼容历史 rows_json 中已移除的字段（如 unregistered）
    public static class AbyssRow {
        private Integer rank;
        private String name;
        private String nameDisplay;
        private String uid;
        private Long damage;
        private Integer challenges;
        private Boolean qualified;
        private Integer points;
        private Boolean absent;
        /** 家族管理的出勤报备标记：leave=已请假 / unexcused=未请假；null=未标记。
         *  仅用于出勤预警展示拆分，不改变缺勤/请假次数与积分规则口径。 */
        private String leaveMark;
    }
}
