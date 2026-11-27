package com.ninja.family.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Announcement;
import com.ninja.family.entity.Member;
import com.ninja.family.mapper.*;
import com.ninja.family.security.AccessControl;
import com.ninja.family.security.TokenUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 管理职位人数上限与职位变更公告回归测试。
 * 覆盖：达上限拒绝、本人同角色重复任命放行、非管理角色不占额、名额统计、公告自动发布。
 * 不连数据库——全部依赖用 Mockito mock。
 */
class RoleQuotaTest {

    private MemberService service;
    private MemberMapper memberMapper;
    private AnnouncementMapper announcementMapper;
    private FamilyUserMapper userMapper;
    private TokenUtil tokenUtil;
    private IdGenerator idGen;

    private final ChangeRecordMapper changeMapper = mock(ChangeRecordMapper.class);
    private final ImportRecordMapper importMapper = mock(ImportRecordMapper.class);
    private final TenantMapper tenantMapper = mock(TenantMapper.class);
    private final PasswordHasher hasher = mock(PasswordHasher.class);

    @BeforeEach
    void setUp() {
        memberMapper = mock(MemberMapper.class);
        announcementMapper = mock(AnnouncementMapper.class);
        userMapper = mock(FamilyUserMapper.class);
        tokenUtil = mock(TokenUtil.class);
        idGen = mock(IdGenerator.class);
        when(idGen.next(any())).thenAnswer(inv -> "X" + inv.getArgument(0) + "1");

        service = new MemberService(changeMapper, importMapper, announcementMapper, tenantMapper,
                userMapper, hasher, idGen, tokenUtil);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "baseMapper", memberMapper);
        // 默认上限：副族长 2、长老 4（与 application.yml 默认值一致）
        org.springframework.test.util.ReflectionTestUtils.setField(service, "viceLimit", 2);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "elderLimit", 4);
    }

    private Member member(String id, String account, String role) {
        Member m = new Member();
        m.setId(id); m.setTenantId("T001"); m.setAccount(account);
        m.setName(account + "-昵称"); m.setNameDisplay(account + "-昵称");
        m.setRole(role); m.setStatus("active");
        return m;
    }

    /** 所有 selectCount 返回同一人数（单次调用场景） */
    private void mockCount(long count) {
        when(memberMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(count);
    }

    @Test
    void viceAtLimitRejected() {
        Member target = member("M9", "9001", AccessControl.ROLE_MEMBER);
        when(memberMapper.selectById("M9")).thenReturn(target);
        mockCount(2L);

        BizDtos.Result r = service.appoint("T001", "M9", "副族长",
                AccessControl.ROLE_LEADER, "leader1");

        assertFalse(r.isOk());
        assertTrue(r.getMessage().contains("副族长最多可任命 2 人"));
        verify(memberMapper, never()).updateById(any(Member.class));
        verifyNoInteractions(announcementMapper);
    }

    @Test
    void elderAtLimitRejected() {
        Member target = member("M9", "9001", AccessControl.ROLE_MEMBER);
        when(memberMapper.selectById("M9")).thenReturn(target);
        mockCount(4L);

        BizDtos.Result r = service.appoint("T001", "M9", "长老",
                AccessControl.ROLE_LEADER, "leader1");

        assertFalse(r.isOk());
        assertTrue(r.getMessage().contains("长老最多可任命 4 人"));
    }

    @Test
    void sameRoleReappointmentAllowedEvenAtLimit() {
        // 本人已是副族长，重复设置不应被名额拦截（appoint 内跳过 selectCount）
        Member target = member("M9", "9001", AccessControl.ROLE_VICE);
        when(memberMapper.selectById("M9")).thenReturn(target);

        BizDtos.Result r = service.appoint("T001", "M9", "副族长",
                AccessControl.ROLE_LEADER, "leader1");

        assertTrue(r.isOk(), "本人已是副族长，重复任命应放行");
        verify(memberMapper, never()).selectCount(any());
        verify(memberMapper).updateById(any(Member.class));
    }

    @Test
    void demoteToMemberNotLimited() {
        Member target = member("M9", "9001", AccessControl.ROLE_VICE);
        when(memberMapper.selectById("M9")).thenReturn(target);
        mockCount(999L); // 成员数很多也不影响降为 member

        BizDtos.Result r = service.appoint("T001", "M9", "成员",
                AccessControl.ROLE_LEADER, "leader1");
        assertTrue(r.isOk());
    }

    @Test
    void appointBelowLimitSucceedsAndAnnounces() {
        Member target = member("M9", "9001", AccessControl.ROLE_MEMBER);
        when(memberMapper.selectById("M9")).thenReturn(target);
        mockCount(1L);
        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        BizDtos.Result r = service.appoint("T001", "M9", "副族长",
                AccessControl.ROLE_LEADER, "族长A");

        assertTrue(r.isOk());
        ArgumentCaptor<Announcement> cap = ArgumentCaptor.forClass(Announcement.class);
        verify(announcementMapper).insert(cap.capture());
        assertEquals("职位变更公告", cap.getValue().getTitle());
        assertTrue(cap.getValue().getContent().contains("族长A 任命"));
        assertTrue(cap.getValue().getContent().contains("副族长"));
        verify(tokenUtil).bump("9001");
    }

    @Test
    void roleLimitStatusReportsCurrentAndLimit() {
        // roleLimitStatus 依次查 vice、elder 两次
        AtomicInteger calls = new AtomicInteger(0);
        when(memberMapper.selectCount(any(LambdaQueryWrapper.class))).thenAnswer(inv ->
                calls.getAndIncrement() == 0 ? 2L : 3L);

        Map<String, Object> status = service.roleLimitStatus("T001");
        @SuppressWarnings("unchecked") Map<String, Object> vice = (Map<String, Object>) status.get("vice");
        @SuppressWarnings("unchecked") Map<String, Object> elder = (Map<String, Object>) status.get("elder");

        assertEquals(2L, vice.get("current"));
        assertEquals(2, vice.get("limit"));
        assertEquals(true, vice.get("full"));
        assertEquals(3L, elder.get("current"));
        assertEquals(4, elder.get("limit"));
        assertEquals(false, elder.get("full"));
    }
}
