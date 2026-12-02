package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "t_redemption", autoResultMap = true)
public class Redemption {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("member_id")
    private String memberId;
    @TableField("item_id")
    private String itemId;
    @TableField("item_name")
    private String itemName;
    private Integer cost;
    private String status;
    private LocalDateTime applied;
    private String contact;
    private String note;
    private String reviewer;
    /** 审核说明/驳回原因 */
    @TableField("review_note")
    private String reviewNote;
    @TableField(value = "timeline_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<TimelineEntry> timeline;

    @Data
    public static class TimelineEntry {
        private String t;
        private String text;
        private String who;
    }
}
