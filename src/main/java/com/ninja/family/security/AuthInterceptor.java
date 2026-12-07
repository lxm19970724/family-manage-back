package com.ninja.family.security;

import com.ninja.family.common.BusinessException;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** 鉴权拦截器：解析 JWT -> 建立上下文 -> 订阅到期拦截 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
    private final JwtUtil jwtUtil;
    private final TokenUtil tokenUtil;
    private final SubscriptionGuard subscriptionGuard;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new BusinessException(4010, 401, "未登录或 token 缺失");
        }
        Claims claims;
        try {
            claims = jwtUtil.parse(auth.substring(7));
        } catch (Exception e) {
            throw new BusinessException(4011, 401, "token 无效或已过期，请重新登录");
        }
        // 令牌吊销校验：已登出（jti 命中黑名单）或账号版本变更（角色/密码/停用）即拒绝
        if (tokenUtil.isInvalidated(auth.substring(7), claims)) {
            throw new BusinessException(4011, 401, "会话已失效，请重新登录");
        }
        String account = claims.getSubject();
        String role = claims.get("role", String.class);
        String tenantId = claims.get("tenantId", String.class);
        String memberId = claims.get("memberId", String.class);
        String name = claims.get("name", String.class);

        LoginUser user = new LoginUser(account, name, role, tenantId, memberId);
        VisitorContext.set(user);

        // 租户管理员只允许会话接口与家族管理接口（成员建档 + 任命族长）。
        // 放在拦截器层而非逐个 Controller，避免未加权限点的读取接口（战报/公告等）成为漏网之鱼。
        if (AccessControl.ROLE_ADMIN.equals(role) && !isAdminAllowed(request.getRequestURI())) {
            throw BusinessException.forbidden("租户管理员仅可访问家族管理，无权访问家族内部管理");
        }

        // 地区信息仅用于「成员分布」统计，不再作为全局准入门槛：
        // 未录入省/市/县的成员可正常使用全部功能，其人数在 /geo/stats 中归入「未录入」分组。

        // 每次请求校验订阅状态，到期即拒绝（会话中途到期也能拦住）
        subscriptionGuard.assertActive(tenantId);
        return true;
    }

    private static boolean isAdminAllowed(String uri) {
        String path = uri == null ? "" : uri;
        return path.equals("/api/auth/me")
                || path.equals("/api/auth/logout")
                || path.equals("/api/health")
                || path.equals("/api/auth/health")
                || path.startsWith("/api/leader-appoint/")
                || path.startsWith("/api/geo/");
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        VisitorContext.clear();
    }
}
