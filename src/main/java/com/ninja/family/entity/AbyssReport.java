package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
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
    public static class AbyssRow {
        private Integer rank;
        private String name;
        private String nameDisplay;
        private String uid;
        private Long damage;
        private Integer challenges;
        private Boolean qualified;
        private Boolean unregistered;
        private Integer points;
        private Boolean absent;
    }
}
