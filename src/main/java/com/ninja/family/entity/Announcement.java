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
}
