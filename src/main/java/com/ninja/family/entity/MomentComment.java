package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/** 动态评论明细：替代旧 t_moment.comments_json */
@Data
@TableName(value = "t_moment_comment", autoResultMap = true)
public class MomentComment {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("moment_id")
    private String momentId;
    /** 评论人成员ID（历史迁移数据可能为空） */
    @TableField("member_id")
    private String memberId;
    @TableField("member_name")
    private String memberName;
    @TableField("content")
    private String content;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
