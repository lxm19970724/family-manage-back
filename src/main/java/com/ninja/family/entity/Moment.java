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
    private String content;
    @TableField(value = "images_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<String> images;
    private LocalDateTime time;
    private Integer likes;
    /** 点赞人名单不落库：应用账号无 DDL 权限无法加列，改由前端 localStorage 判重，后端只维护 likes 计数 */
    @TableField(exist = false)
    private List<String> likedBy;
    @TableField(value = "comments_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<Comment> comments;

    @Data
    public static class Comment {
        private String name;
        private String text;
    }
}
