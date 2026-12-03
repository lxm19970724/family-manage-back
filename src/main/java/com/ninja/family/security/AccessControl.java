package com.ninja.family.security;

import java.util.*;

/**
 * 角色—页面权限矩阵，与前端 session.ts 的 ACCESS 严格对齐。
 * 后端为权威实现；前端仅作展示层过滤。
 */
public final class AccessControl {
    private AccessControl() {}

    public static final String ROLE_DEV = "dev";
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_LEADER = "leader";
    public static final String ROLE_VICE = "vice";
    public static final String ROLE_ELDER = "elder";
    public static final String ROLE_MEMBER = "member";

    /** 租户管理员唯一可用的页面：家族管理（成员建档 + 家族身份任命） */
    public static final String PAGE_LEADER_APPOINT = "leader-appoint";

    private static final Map<String, Set<String>> ACCESS = new HashMap<>();

    static {
        // 租户管理员：家族管理（成员建档 + 家族身份任命）
        ACCESS.put(ROLE_ADMIN, set(PAGE_LEADER_APPOINT));
        ACCESS.put(ROLE_LEADER, set("dashboard", "members", "changes", "abyss", "records", "points", "rules", "rewards", "redemptions", "approvals", "content", "subscription", "settings", "audit", "my-moments", "my-profile", "mobile"));
        ACCESS.put(ROLE_VICE, set("dashboard", "members", "changes", "abyss", "records", "points", "rules", "rewards", "redemptions", "approvals", "content", "subscription", "settings", "audit", "my-moments", "my-profile", "mobile"));
        ACCESS.put(ROLE_ELDER, set("dashboard", "members", "changes", "abyss", "records", "points", "rules", "rewards", "redemptions", "approvals", "content", "my-moments", "my-profile", "mobile"));
        ACCESS.put(ROLE_MEMBER, set("my-overview", "my-records", "my-points", "my-shop", "my-requests", "my-notices", "my-moments", "my-profile", "my-team", "mobile"));
        ACCESS.put(ROLE_DEV, set("dev-overview", "dev-tenants", "dev-new", "dev-billing", "dev-accounts", "dev-log", "dev-settings"));
    }

    /** 积分管理页：族长/副族长/长老默认可用，仅分发账号拦截 */
    public static final String PAGE_POINTS = "points";

    /** 积分类页面：仍需家族按角色二次授权（兑换与成员侧页面） */
    public static final Set<String> POINT_PAGES = set("rewards", "redemptions", "my-points", "my-shop", "my-requests");

    /** 所有积分相关页面：平台分发账号一律拦截 */
    public static final Set<String> POINT_RELATED_PAGES = set(PAGE_POINTS, "approvals", "rewards", "redemptions", "my-points", "my-shop", "my-requests");

    /** 可在家族设置中开关兑换权限的管理角色（租户管理员不参与积分；积分管理页默认开放） */
    public static final Set<String> POINT_CONFIG_ROLES = set(ROLE_LEADER, ROLE_VICE, ROLE_ELDER);

    /** 家族管理身份：任免时自动生成公告；豪杰/精英/新锐等荣誉身份不在此列 */
    public static final Set<String> MANAGEMENT_ROLES = set(ROLE_LEADER, ROLE_VICE, ROLE_ELDER);

    private static Set<String> set(String... items) {
        return new HashSet<>(Arrays.asList(items));
    }

    public static boolean can(String role, String pageId) {
        if (role == null) return false;
        Set<String> pages = ACCESS.get(role);
        return pages != null && pages.contains(pageId);
    }

    public static Set<String> pagesOf(String role) {
        return ACCESS.getOrDefault(role, Collections.emptySet());
    }

    public static boolean isPointPage(String pageId) {
        return POINT_PAGES.contains(pageId);
    }

    /** 积分相关页面（含积分管理页），用于统一拦截平台分发账号 */
    public static boolean isPointRelatedPage(String pageId) {
        return POINT_RELATED_PAGES.contains(pageId);
    }

    /**
     * 任命权限：租户管理员可设置任意家族身份；家族内部按管理层级逐级授权。
     * 荣誉身份（豪杰/精英/新锐）与「成员」同属 member 角色码，展示身份由 title 决定。
     */
    public static List<String> appointableRoles(String role) {
        return switch (role == null ? "" : role) {
            case ROLE_ADMIN -> List.of(ROLE_LEADER, ROLE_VICE, ROLE_ELDER, ROLE_MEMBER);
            case ROLE_LEADER -> List.of(ROLE_VICE, ROLE_ELDER, ROLE_MEMBER);
            case ROLE_VICE -> List.of(ROLE_ELDER, ROLE_MEMBER);
            case ROLE_ELDER -> List.of(ROLE_MEMBER);
            default -> List.of();
        };
    }

    public static String homePath(String role) {
        return switch (role == null ? "" : role) {
            case ROLE_ADMIN -> "/leader-appoint";
            case ROLE_LEADER, ROLE_VICE, ROLE_ELDER -> "/dashboard";
            case ROLE_MEMBER -> "/my-overview";
            case ROLE_DEV -> "/dev-overview";
            default -> "/login";
        };
    }
}
