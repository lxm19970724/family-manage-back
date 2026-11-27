package com.ninja.family.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.FamilyUser;
import com.ninja.family.entity.Member;
import com.ninja.family.mapper.*;
import com.ninja.family.security.AccessControl;
import com.ninja.family.security.TokenUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 族长转让回归测试：验证授权边界（仅 leader 可转、不能转给自己/分发账号/非在家族）
 * 与成功路径的角色互换（原族长降 member、接任人升 leader、双方 token 失效）。
 * 不连数据库——全部依赖用 Mockito mock。
 */
class LeaderTransferTest {

    private MemberService service;
    private MemberMapper memberMapper;
    private FamilyUserMapper userMapper;
    private TokenUtil tokenUtil;
    private IdGenerator idGen;

    private final ChangeRecordMapper changeMapper = mock(ChangeRecordMapper.class);
    private final ImportRecordMapper importMapper = mock(ImportRecordMapper.class);
    private final AnnouncementMapper announcementMapper = mock(AnnouncementMapper.class);
    private final TenantMapper tenantMapper = mock(TenantMapper.class);
    private final PasswordHasher hasher = mock(PasswordHasher.class);

    @BeforeEach
    void setUp() {
        memberMapper = mock(MemberMapper.class);
        userMapper = mock(FamilyUserMapper.class);
        tokenUtil = mock(TokenUtil.class);
        idGen = mock(IdGenerator.class);
        when(idGen.next(any())).thenAnswer(inv -> "X" + inv.getArgument(0) + "1");

        service = new MemberService(changeMapper, importMapper, announcementMapper, tenantMapper,
                userMapper, hasher, idGen, tokenUtil);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "baseMapper", memberMapper);
    }

    private Member member(String id, String account, String role, String status) {
        Member m = new Member();
        m.setId(id); m.setTenantId("T001"); m.setAccount(account);
        m.setName(account + "-昵称"); m.setNameDisplay(account + "-昵称");
        m.setRole(role); m.setStatus(status);
        return m;
    }

    @Test
    void nonLeaderCannotTransfer() {
        for (String role : new String[]{AccessControl.ROLE_ADMIN, AccessControl.ROLE_VICE,
                AccessControl.ROLE_ELDER, AccessControl.ROLE_MEMBER}) {
            BizDtos.Result r = service.transferLeader("T001", "M2", role, "leader1");
            assertFalse(r.isOk(), role + " 不应能转让族长");
        }
        verifyNoInteractions(memberMapper);
    }

    @Test
    void leaderCannotTransferToSelf() {
        Member leader = member("M1", "leader1", AccessControl.ROLE_LEADER, "active");
        when(memberMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(leader);
        when(memberMapper.selectById("M1")).thenReturn(leader);

        BizDtos.Result r = service.transferLeader("T001", "M1", AccessControl.ROLE_LEADER, "leader1");
        assertFalse(r.isOk());
        assertTrue(r.getMessage().contains("自己"));
        verify(memberMapper, never()).updateById(any(Member.class));
    }

    @Test
    void leaderCannotTransferToInactiveOrPlatformAccount() {
        Member leader = member("M1", "leader1", AccessControl.ROLE_LEADER, "active");
        when(memberMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(leader);

        Member left = member("M2", "2001", AccessControl.ROLE_MEMBER, "left");
        when(memberMapper.selectById("M2")).thenReturn(left);
        assertFalse(service.transferLeader("T001", "M2", AccessControl.ROLE_LEADER, "leader1").isOk(),
                "已退出成员不可接任");

        Member active = member("M3", "3001", AccessControl.ROLE_MEMBER, "active");
        when(memberMapper.selectById("M3")).thenReturn(active);
        FamilyUser platformUser = new FamilyUser();
        platformUser.setPasswordHash("platform$uuid");
        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(platformUser);
        BizDtos.Result r = service.transferLeader("T001", "M3", AccessControl.ROLE_LEADER, "leader1");
        assertFalse(r.isOk(), "平台分发账号不可接任族长");
        assertTrue(r.getMessage().contains("分发"));
    }

    @Test
    void transferSwapsRolesAndBumpsBothTokens() {
        Member leader = member("M1", "leader1", AccessControl.ROLE_LEADER, "active");
        Member successor = member("M2", "2001", AccessControl.ROLE_MEMBER, "active");
        when(memberMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(leader);
        when(memberMapper.selectById("M2")).thenReturn(successor);
        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        BizDtos.Result r = service.transferLeader("T001", "M2", AccessControl.ROLE_LEADER, "leader1");
        assertTrue(r.isOk(), r.getMessage());

        ArgumentCaptor<Member> captor = ArgumentCaptor.forClass(Member.class);
        verify(memberMapper, times(2)).updateById(captor.capture());
        Member updatedLeader = captor.getAllValues().get(0);
        Member updatedSuccessor = captor.getAllValues().get(1);
        assertEquals(AccessControl.ROLE_MEMBER, updatedLeader.getRole(), "原族长应降为普通成员");
        assertNull(updatedLeader.getTitle(), "原族长称号应清空");
        assertEquals(AccessControl.ROLE_LEADER, updatedSuccessor.getRole(), "接任人应升为族长");
        assertEquals("族长", updatedSuccessor.getTitle(), "接任人 title 应为族长");

        verify(tokenUtil).bump("leader1");
        verify(tokenUtil).bump("2001");
        verify(announcementMapper).insert(any(com.ninja.family.entity.Announcement.class));
        verify(changeMapper, times(2)).insert(any(com.ninja.family.entity.ChangeRecord.class));
    }
}
