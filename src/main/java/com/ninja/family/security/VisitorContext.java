package com.ninja.family.security;

/** 登录主体与租户隔离上下文（ThreadLocal，请求结束必须 clear） */
public final class VisitorContext {
    private static final ThreadLocal<LoginUser> CURRENT = new ThreadLocal<>();

    public static void set(LoginUser user) {
        CURRENT.set(user);
    }

    public static LoginUser current() {
        return CURRENT.get();
    }

    public static String tenantId() {
        LoginUser u = CURRENT.get();
        return u == null ? null : u.getTenantId();
    }

    public static String account() {
        LoginUser u = CURRENT.get();
        return u == null ? null : u.getAccount();
    }

    public static String memberId() {
        LoginUser u = CURRENT.get();
        return u == null ? null : u.getMemberId();
    }

    public static String role() {
        LoginUser u = CURRENT.get();
        return u == null ? null : u.getRole();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
