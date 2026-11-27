package com.ninja.family.security;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存版令牌吊销表（无 Redis 依赖）。
 *
 * 两类失效：
 * 1) jti 黑名单：精确吊销单个 token（登出场景），key=jti；
 * 2) 账号 epoch：账号级版本号，角色/密码/状态变更时 +1，使该账号所有旧 token 立即失效。
 *
 * 注意：内存实现仅单实例有效、重启后失效记录清空。多实例/生产环境应替换为 Redis，
 * 接口保持不变即可平滑迁移。JWT 有效期 24h，重启导致的历史 token 复活在重启场景可接受，
 * 关键是角色/密码变更与登出在运行期内即时生效。
 */
@Component
public class TokenRevocationStore {
    /** jti -> 该 token 的过期时间（epoch ms），用于惰性清理 */
    private final Map<String, Long> blacklist = new ConcurrentHashMap<>();
    /** 账号 -> 令牌版本号（初始 0，变更时递增） */
    private final Map<String, Long> epochs = new ConcurrentHashMap<>();

    /** 拉黑单个 token 的 jti；expMillis 为该 token 到期时间，过期后条目自动失效 */
    public void revoke(String jti, long expMillis) {
        if (jti == null || jti.isBlank()) return;
        blacklist.put(jti, expMillis);
        purgeExpired();
    }

    public boolean isRevoked(String jti) {
        if (jti == null || jti.isBlank()) return false;
        Long exp = blacklist.get(jti);
        if (exp == null) return false;
        if (exp <= System.currentTimeMillis()) {
            blacklist.remove(jti);
            return false;
        }
        return true;
    }

    /** 账号令牌版本：签发时写入 JWT 的 ver claim */
    public long epochOf(String account) {
        return epochs.getOrDefault(account, 0L);
    }

    /** 账号版本 +1，使该账号全部已签发 token 失效 */
    public long bump(String account) {
        if (account == null) return 0L;
        long next = epochs.getOrDefault(account, 0L) + 1;
        epochs.put(account, next);
        return next;
    }

    /** 校验 token 携带的版本是否仍为当前版本 */
    public boolean isStale(String account, long presentedEpoch) {
        return presentedEpoch != epochOf(account);
    }

    private void purgeExpired() {
        long now = System.currentTimeMillis();
        blacklist.entrySet().removeIf(e -> e.getValue() <= now);
    }

    /** 仅供运维/测试：当前黑名单条目数与已提版本账号数 */
    public int blacklistSize() {
        purgeExpired();
        return blacklist.size();
    }
}
