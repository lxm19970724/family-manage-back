package com.ninja.family.service;

import com.ninja.family.entity.TenantConfig;
import com.ninja.family.mapper.TenantConfigMapper;
import com.ninja.family.security.AccessControl;
import com.ninja.family.security.LoginUser;
import com.ninja.family.security.VisitorContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 权限回归：兑换页 fail-close，积分管理页对家族管理角色默认开放，分发账号始终拦截 */
class PermissionServiceTest {

    private final TenantConfigMapper configMapper = mock(TenantConfigMapper.class);
    private final PermissionService service = new PermissionService(configMapper);

    @AfterEach
    void clear() {
        VisitorContext.clear();
    }

    @Test
    void leaderCanUsePointsManagementByDefault() {
        when(configMapper.selectOne(any())).thenReturn(null);
        LoginUser leader = new LoginUser("leader1", "族长", AccessControl.ROLE_LEADER, "T001", "M1");

        assertTrue(service.can(leader, "points"), "积分管理页（手动加减分/流水）默认开放");
        assertFalse(service.can(leader, "redemptions"), "兑换页无配置仍 fail-close 拒绝");
    }

    @Test
    void leaderRedemptionPageAllowedWhenExplicitlyGranted() {
        TenantConfig cfg = new TenantConfig();
        cfg.setPointRoles(List.of(AccessControl.ROLE_LEADER));
        when(configMapper.selectOne(any())).thenReturn(cfg);
        LoginUser leader = new LoginUser("leader1", "族长", AccessControl.ROLE_LEADER, "T001", "M1");

        assertTrue(service.can(leader, "redemptions"), "显式授权后兑换页放行");
    }

    @Test
    void memberPersonalPointPageNotBlockedByMissingConfig() {
        when(configMapper.selectOne(any())).thenReturn(null);
        LoginUser member = new LoginUser("200116265", "成员", AccessControl.ROLE_MEMBER, "T001", "M2");

        assertTrue(service.can(member, "my-points"), "member 个人积分页不参与二次授权，不应误伤");
    }

    @Test
    void distributedFamilyRoleStillBlockedFromPoints() {
        TenantConfig cfg = new TenantConfig();
        cfg.setDistributedAccounts(List.of("leader@distributed"));
        when(configMapper.selectOne(any())).thenReturn(cfg);
        LoginUser distributed = new LoginUser("leader@distributed", "分发账号", AccessControl.ROLE_LEADER, "T001", null);

        assertFalse(service.can(distributed, "points"), "分发账号即便挂家族角色也不得接触积分");
        assertFalse(service.can(distributed, "approvals"), "分发账号同样不得进入审批管理页");
    }

    @Test
    void distributedAccountBlockedFromPointPages() {
        TenantConfig cfg = new TenantConfig();
        cfg.setDistributedAccounts(List.of("admin@xingyuan"));
        when(configMapper.selectOne(any())).thenReturn(cfg);
        LoginUser admin = new LoginUser("admin@xingyuan", "管理员", AccessControl.ROLE_ADMIN, "T001", null);

        assertFalse(service.can(admin, "points"), "平台分发账号一律不得访问积分页");
    }
}
