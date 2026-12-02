package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 扣分记录：管理员直接登记扣分，成员可申诉，管理员审批申诉。
 * status: active=扣分生效 / appealed=申诉待审核 / revoked=申诉通过已返还 / rejected=申诉驳回。
 */
@Data
@TableName("t_point_deduction")
public class PointDeduction {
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
    /** 扣分分值，正数存储，扣分流水记为 -points */
    private Integer points;
    /** 扣分事由 */
    private String reason;
    /** active / appealed / revoked / rejected */
    private String status;
    /** 登记人 */
    private String operator;
    /** 展示用：登记人昵称（service 按账号回填，不落库） */
    @TableField(exist = false)
    private String operatorName;
    @TableField("created_at")
    private LocalDateTime createdAt;
    /** 申诉理由 */
    @TableField("appeal_reason")
    private String appealReason;
    @TableField("appealed_at")
    private LocalDateTime appealedAt;
    /** 申诉审核人 */
    private String reviewer;
    @TableField("reviewed_at")
    private LocalDateTime reviewedAt;
    /** 审核说明 */
    @TableField("review_note")
    private String reviewNote;
}
