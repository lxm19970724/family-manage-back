package com.ninja.family.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** JWT 生成与解析（jjwt 0.12.x）。claims 含 tenantId/role，与服务平台约定一致。 */
@Slf4j
@Component
public class JwtUtil {
    @Value("${jwt.secret}")
    private String secret;
    @Value("${jwt.expiration}")
    private long expiration;

    private final TokenRevocationStore revocationStore;

    public JwtUtil(TokenRevocationStore revocationStore) {
        this.revocationStore = revocationStore;
    }

    private SecretKey key() {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("jwt.secret 必须至少 32 字节");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    public String generate(String account, String name, String role, String tenantId, Map<String, Object> extra) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("name", name);
        claims.put("role", role);
        claims.put("tenantId", tenantId);
        // 令牌吊销：唯一 id 用于登出精确拉黑；ver 用于账号级版本失效
        claims.put("jti", UUID.randomUUID().toString());
        claims.put("ver", revocationStore.epochOf(account));
        if (extra != null) claims.putAll(extra);
        return Jwts.builder()
                .claims(claims)
                .subject(account)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key())
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
