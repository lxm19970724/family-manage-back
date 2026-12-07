package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "t_moment", autoResultMap = true)
public class Moment {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("member_id")
    private String memberId;
    /** 作者昵称：由 ContentService 从 t_member 按 member_id 填充（非表字段，避免暴露 memberId 兜底串） */
    @TableField(exist = false)
    private String memberName;
    /** 作者头像：由 ContentService 从 t_member 填充（非表字段） */
    @TableField(exist = false)
    private String memberAvatar;
    private String content;
    @TableField(value = "images_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<String> images;
    private LocalDateTime time;
    private Integer likes;
    /** 点赞人昵称列表：由 ContentService 从 t_moment_like 填充（非表字段） */
    @TableField(exist = false)
    private List<String> likedBy;
    /** 当前登录成员是否已赞：由 ContentService 按 t_moment_like 判定（非表字段） */
    @TableField(exist = false)
    private Boolean likedByMe;
    /** 评论明细：由 ContentService 从 t_moment_comment 填充；旧 comments_json 仅作历史兼容不再写入 */
    @TableField(exist = false)
    private List<Comment> comments;

    @Data
    public static class Comment {
        private String memberId;
        private String name;
        private String text;
        /** 评论时间（yyyy-MM-dd HH:mm）；历史迁移数据回退为动态时间 */
        private String time;
    }
}
