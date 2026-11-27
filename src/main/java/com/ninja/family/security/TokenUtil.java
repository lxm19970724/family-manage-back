package com.ninja.family.security;

import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 令牌吊销工具：统一读取 token 的 jti/ver，并施加黑名单与账号版本校验。
 * 解析失败由调用方（拦截器）处理为 401，这里只负责判定"是否应视为失效"。
 */
@Component
@RequiredArgsConstructor
public class TokenUtil {
    private final JwtUtil jwtUtil;
    private final TokenRevocationStore store;

    /** token 是否已被登出或账号版本已变更 */
    public boolean isInvalidated(String token, Claims claims) {
        String jti = claims.get("jti", String.class);
        if (store.isRevoked(jti)) return true;
        Long ver = claims.get("ver", Long.class);
        if (ver == null) {
            // 老 token（无 ver）一律视为失效，强制重新登录以携带版本号
            return true;
        }
        return store.isStale(claims.getSubject(), ver);
    }

    public long currentEpoch(String account) {
        return store.epochOf(account);
    }

    public void bump(String account) {
        store.bump(account);
    }

    /** 登出：把该 token 的 jti 加入黑名单直到自然过期 */
    public void revoke(String token) {
        try {
            Claims claims = jwtUtil.parse(token);
            String jti = claims.get("jti", String.class);
            if (jti != null) store.revoke(jti, claims.getExpiration().getTime());
        } catch (Exception ignored) {
            // 无效 token 无需吊销
        }
    }
}
