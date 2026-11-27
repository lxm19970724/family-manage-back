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
    @TableField(value = "comments_json", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class)
    private List<Comment> comments;

    @Data
    public static class Comment {
        private String name;
        private String text;
    }
}
