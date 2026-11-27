package com.ninja.family.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 家族（租户）基础信息。
 * 注意：plan/seats/expireAt/status 为服务平台的冗余快照；真值在服务平台。
 */
@Data
@TableName("t_tenant")
public class Tenant {
    @TableId(type = IdType.INPUT)
    private String id;
    private String name;
    @TableField("short_name")
    private String shortName;
    private String server;
    private Integer level;
    private String leader;
    private String avatar;
    private Integer cap;
    @TableField("registration_region")
    private String registrationRegion;
    private LocalDate founded;
    private String motto;
    @TableField("created_at")
    private LocalDateTime createdAt;
    private String plan;
    private Integer seats;
    @TableField("expire_at")
    private LocalDate expireAt;
    private String status;

    @TableField(exist = false)
    private SubscriptionView subscription;

    @Data
    public static class SubscriptionView {
        private String plan;
        private Integer seats;
        private Integer usedSeats;
        private Integer remaining;
        private LocalDate expireAt;
        private String status;
    }
}
