package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/** 动态点赞明细：一条记录 = 某成员对某条动态的一次点赞 */
@Data
@TableName(value = "t_moment_like", autoResultMap = true)
public class MomentLike {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("moment_id")
    private String momentId;
    @TableField("member_id")
    private String memberId;
    /** 点赞人昵称快照，避免成员改名后历史点赞显示错乱 */
    @TableField("member_name")
    private String memberName;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
