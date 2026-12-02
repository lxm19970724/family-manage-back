package com.ninja.family.security;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 权限矩阵单元测试（P0-1 相关）：锁定角色—页面边界，防止回归 */
class AccessControlTest {

    @Test
    void adminOnlyAppointsLeader() {
        assertFalse(AccessControl.can(AccessControl.ROLE_ADMIN, "dashboard"),
                "租户管理员无权访问管理总览");
        assertFalse(AccessControl.can(AccessControl.ROLE_ADMIN, "redemptions"),
                "租户管理员无权访问兑换管理");
        assertEquals(List.of(AccessControl.ROLE_LEADER, AccessControl.ROLE_VICE,
                        AccessControl.ROLE_ELDER, AccessControl.ROLE_MEMBER),
                AccessControl.appointableRoles(AccessControl.ROLE_ADMIN),
                "租户管理员可设置任意家族身份");
    }

    @Test
    void memberCannotReachAdminPages() {
        assertTrue(AccessControl.can(AccessControl.ROLE_MEMBER, "my-points"));
        assertFalse(AccessControl.can(AccessControl.ROLE_MEMBER, "dashboard"));
        assertFalse(AccessControl.can(AccessControl.ROLE_MEMBER, "redemptions"));
        assertFalse(AccessControl.can(AccessControl.ROLE_MEMBER, "admin"));
    }

    @Test
    void unknownRoleAndNullAreDenied() {
        assertFalse(AccessControl.can(null, "dashboard"));
        assertFalse(AccessControl.can("hacker", "dashboard"));
    }

    @Test
    void pointPagesRequireExplicitRoleGrant() {
        assertTrue(AccessControl.isPointPage("my-shop"));
        assertTrue(AccessControl.isPointPage("redemptions"));
        assertFalse(AccessControl.isPointPage("dashboard"));
        // 只有管理链角色参与积分二次授权，member 的个人积分页不受影响
        assertTrue(AccessControl.POINT_CONFIG_ROLES.contains(AccessControl.ROLE_LEADER));
        assertFalse(AccessControl.POINT_CONFIG_ROLES.contains(AccessControl.ROLE_MEMBER));
    }
}
