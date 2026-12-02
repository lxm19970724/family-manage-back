package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_announcement")
public class Announcement {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private String kind;
    private String title;
    private String content;
    private String image;
    private Boolean pinned;
    private String status;
    @TableField("published_at")
    private LocalDateTime publishedAt;
    private String publisher;
    private Boolean auto;
    private String tag;
    /** 可见队伍ID：空=全家族可见；非空=仅该队成员与管理端可见（深渊队长变动公告） */
    @TableField("team_id")
    private String teamId;
}
