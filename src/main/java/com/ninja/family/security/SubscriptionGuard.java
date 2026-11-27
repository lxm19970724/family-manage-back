package com.ninja.family.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.common.BusinessException;
import com.ninja.family.entity.Tenant;
import com.ninja.family.mapper.TenantMapper;
import com.ninja.family.service.PlatformAccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 订阅到期守卫。
 * 家族端不存订阅真值——真值在服务平台；本地冗余快照做快速判定，
 * 开启 platform.subscription-check 后每次关键请求实时回查服务平台复核（fail-close）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionGuard {
    private final TenantMapper tenantMapper;
    private final PlatformAccountService platformAccountService;

    @Value("${platform.subscription-check:true}")
    private boolean subscriptionCheck;

    /** 判定是否到期：status=expired/locked 或 expireAt 早于今天 */
    public boolean isExpired(String tenantId) {
        Tenant t = tenantMapper.selectOne(
                Wrappers.lambdaQuery(Tenant.class).eq(Tenant::getId, tenantId).select(Tenant::getStatus, Tenant::getExpireAt));
        if (t == null) return true;
        if ("expired".equals(t.getStatus()) || "locked".equals(t.getStatus())) return true;
        return t.getExpireAt() != null && t.getExpireAt().isBefore(LocalDate.now());
    }

    /** 登录时调用：到期直接抛 403 + SUBSCRIPTION_EXPIRED */
    public void assertActive(String tenantId) {
        if (isExpired(tenantId)) {
            throw BusinessException.subscriptionExpired();
        }
        // 开启实时复核：直接查服务平台 tenant 真值，平台锁定/到期立即生效。
        // 真值与快照冲突时以平台为准（fail-close），杜绝篡改本地快照绕过。
        if (subscriptionCheck && platformAccountService.isExpired(tenantId)) {
            throw BusinessException.subscriptionExpired();
        }
    }
}
