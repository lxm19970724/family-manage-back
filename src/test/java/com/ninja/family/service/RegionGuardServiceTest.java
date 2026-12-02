package com.ninja.family.service;

import com.ninja.family.entity.FamilyUser;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.TenantConfig;
import com.ninja.family.mapper.FamilyUserMapper;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.TenantConfigMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 地区强制录入判定：分发账号豁免，其余账号必须补齐省/市/区三级 */
class RegionGuardServiceTest {

    private final FamilyUserMapper userMapper = mock(FamilyUserMapper.class);
    private final MemberMapper memberMapper = mock(MemberMapper.class);
    private final TenantConfigMapper configMapper = mock(TenantConfigMapper.class);
    private final RegionGuardService service = new RegionGuardService(userMapper, memberMapper, configMapper);

    private static FamilyUser user(String account, String hash, String memberId) {
        FamilyUser u = new FamilyUser();
        u.setAccount(account);
        u.setPasswordHash(hash);
        u.setMemberId(memberId);
        u.setTenantId("T001");
        return u;
    }

    private static Member member(String id, String province, String city, String district) {
        Member m = new Member();
        m.setId(id);
        m.setTenantId("T001");
        m.setAccount("local_user");
        m.setProvince(province);
        m.setCity(city);
        m.setDistrict(district);
        return m;
    }

    @Test
    void platformDistributedAccountExemptEvenWithoutRegion() {
        when(userMapper.selectOne(any())).thenReturn(user("plat_admin", "platform$uuid", null));
        when(configMapper.selectOne(any())).thenReturn(null);

        RegionGuardService.RegionStatus status = service.status("T001", "plat_admin");

        assertTrue(status.isDistributedAccount());
        assertFalse(status.isRegionCompleted());
        assertFalse(status.isRegionRequired(), "平台分发账号豁免地区录入");
    }

    @Test
    void distributedListAccountExempt() {
        when(userMapper.selectOne(any())).thenReturn(user("seed_admin", "pbkdf2$xxx", "M1"));
        TenantConfig cfg = new TenantConfig();
        cfg.setDistributedAccounts(List.of("seed_admin"));
        when(configMapper.selectOne(any())).thenReturn(cfg);

        RegionGuardService.RegionStatus status = service.status("T001", "seed_admin");

        assertTrue(status.isDistributedAccount());
        assertFalse(status.isRegionRequired(), "分发名单中的本地种子账号同样豁免");
    }

    @Test
    void localAccountWithoutRegionIsRequired() {
        when(userMapper.selectOne(any())).thenReturn(user("local_user", "pbkdf2$xxx", "M1"));
        when(configMapper.selectOne(any())).thenReturn(null);
        when(memberMapper.selectById("M1")).thenReturn(member("M1", null, null, null));

        RegionGuardService.RegionStatus status = service.status("T001", "local_user");

        assertFalse(status.isDistributedAccount());
        assertFalse(status.isRegionCompleted());
        assertTrue(status.isRegionRequired(), "普通成员未录入地区必须强制录入");
    }

    @Test
    void localAccountWithFullRegionIsAllowed() {
        when(userMapper.selectOne(any())).thenReturn(user("local_user", "pbkdf2$xxx", "M1"));
        when(configMapper.selectOne(any())).thenReturn(null);
        when(memberMapper.selectById("M1")).thenReturn(member("M1", "广东省", "深圳市", "南山区"));

        RegionGuardService.RegionStatus status = service.status("T001", "local_user");

        assertTrue(status.isRegionCompleted());
        assertFalse(status.isRegionRequired(), "三级地区齐全后放行");
    }

    @Test
    void partialRegionStillRequired() {
        when(userMapper.selectOne(any())).thenReturn(user("local_user", "pbkdf2$xxx", "M1"));
        when(configMapper.selectOne(any())).thenReturn(null);
        when(memberMapper.selectById("M1")).thenReturn(member("M1", "广东省", "深圳市", null));

        assertTrue(service.status("T001", "local_user").isRegionRequired(), "省/市/区缺一不可");
    }

    @Test
    void memberFallbackByTenantAccount() {
        when(userMapper.selectOne(any())).thenReturn(user("local_user", "pbkdf2$xxx", null));
        when(configMapper.selectOne(any())).thenReturn(null);
        when(memberMapper.selectOne(any())).thenReturn(member("M9", "广东省", "深圳市", "福田区"));

        RegionGuardService.RegionStatus status = service.status("T001", "local_user");

        assertTrue(status.isRegionCompleted(), "未绑定 memberId 时按（租户, 账号）兜底定位");
        verify(memberMapper).selectOne(any());
    }

    @Test
    void unknownAccountFailsClosed() {
        when(userMapper.selectOne(any())).thenReturn(null);
        when(configMapper.selectOne(any())).thenReturn(null);

        assertTrue(service.status("T001", "unknown").isRegionRequired(), "查不到账号按需录入处理，避免绕过");
    }
}
