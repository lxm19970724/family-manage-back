package com.ninja.family.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 令牌吊销表单元测试（P0-3）：覆盖登出黑名单与账号版本失效两条路径 */
class TokenRevocationStoreTest {

    @Test
    void revoke_makesSpecificTokenInvalid() {
        TokenRevocationStore store = new TokenRevocationStore();
        long exp = System.currentTimeMillis() + 60_000;
        store.revoke("jti-1", exp);

        assertTrue(store.isRevoked("jti-1"), "登出的 jti 应命中黑名单");
        assertFalse(store.isRevoked("jti-2"), "其它 token 不受影响");
    }

    @Test
    void expiredBlacklistEntryIsPurged() {
        TokenRevocationStore store = new TokenRevocationStore();
        store.revoke("jti-old", System.currentTimeMillis() - 1000);
        assertFalse(store.isRevoked("jti-old"), "已过期的黑名单条目应自动失效");
    }

    @Test
    void bumpInvalidatesAllPriorVersions() {
        TokenRevocationStore store = new TokenRevocationStore();
        assertEquals(0L, store.epochOf("userA"));

        long v0 = store.epochOf("userA");
        store.bump("userA");
        long v1 = store.epochOf("userA");

        assertTrue(store.isStale("userA", v0), "旧版本的 token 应失效");
        assertFalse(store.isStale("userA", v1), "当前版本的 token 应有效");
        assertFalse(store.isStale("userB", v0), "不影响其它账号");
    }
}
