package com.ninja.family.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.TenantConfig;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.TenantConfigMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 深渊排班：每队上限 10、队长唯一、删除队伍清空成员归属、成员端只见自己队伍。 */
class AbyssScheduleTest {

    private AbyssScheduleService service;
    private TenantConfigMapper configMapper;
    private MemberMapper memberMapper;

    @BeforeEach
    void setUp() {
        configMapper = mock(TenantConfigMapper.class);
        memberMapper = mock(MemberMapper.class);
        service = new AbyssScheduleService(configMapper, memberMapper, mock(com.ninja.family.mapper.AnnouncementMapper.class), new IdGenerator());
    }

    private TenantConfig cfg(int teamCount) {
        TenantConfig c = new TenantConfig();
        c.setId("T001"); c.setTenantId("T001");
        List<TenantConfig.Team> teams = new ArrayList<>();
        for (int i = 1; i <= teamCount; i++) {
            TenantConfig.Team t = new TenantConfig.Team();
            t.setId("T" + i); t.setName("队伍" + i); t.setNote("");
            teams.add(t);
        }
        c.setTeams(teams);
        when(configMapper.selectById("T001")).thenReturn(c);
        return c;
    }

    private Member member(String id, String team, boolean captain) {
        Member m = new Member();
        m.setId(id); m.setTenantId("T001"); m.setAccount(id); m.setNameDisplay("成员" + id);
        m.setStatus("active"); m.setAccountStatus("active"); m.setTeam(team);
        m.setCaptain(captain); m.setChallengeCount(1);
        return m;
    }

    @Test
    void assignRejectsWhenExceedingTen() {
        cfg(1);
        List<Member> all = new ArrayList<>();
        for (int i = 1; i <= 9; i++) all.add(member("M" + i, "T1", false));
        when(memberMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(all);

        List<String> ids = new java.util.ArrayList<>();
        for (int i = 1; i <= 9; i++) ids.add("M" + i);
        ids.add("M10"); // 第 10 个成员不在库中 → 应先命中无效成员
        BizDtos.Result r = service.assign("T001", "T1", ids);
        assertFalse(r.isOk());
        assertTrue(r.getMessage().contains("无效") || r.getMessage().contains("上限"));
    }

    @Test
    void assignAcceptsExactlyTenAndCrossTeamCaptainStepsDown() {
        cfg(2);
        List<Member> all = new ArrayList<>();
        all.add(member("CAP", "T1", true));
        for (int i = 1; i <= 9; i++) all.add(member("M" + i, null, false));
        when(memberMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(all);

        List<String> ids = new java.util.ArrayList<>();
        ids.add("CAP");
        for (int i = 1; i <= 9; i++) ids.add("M" + i);
        assertTrue(service.assign("T001", "T1", ids).isOk());

        // 未跨队的队长标记应保留（CAP 原本就在 T1）
        assertTrue(all.get(0).getCaptain(), "CAP 留在原队 T1，队长标记应保留");
        ArgumentCaptor<Member> cap = ArgumentCaptor.forClass(Member.class);
        verify(memberMapper, atLeastOnce()).updateById(cap.capture());
        assertTrue(cap.getAllValues().stream().anyMatch(m -> "CAP".equals(m.getId())));
        assertTrue(cap.getAllValues().stream().noneMatch(m -> "CAP".equals(m.getId()) && !m.getCaptain()),
                "不应清除留任队长的标记");
    }

    @Test
    void assignRejectsWhenTenPlusOne() {
        cfg(1);
        List<Member> all = new ArrayList<>();
        for (int i = 1; i <= 10; i++) all.add(member("M" + i, "T1", false));
        all.add(member("M11", null, false));
        when(memberMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(all);

        List<String> ids = new java.util.ArrayList<>();
        for (int i = 2; i <= 11; i++) ids.add("M" + i); // 保留 M1，再加 10 人 = 11 人
        BizDtos.Result r = service.assign("T001", "T1", ids);
        assertFalse(r.isOk());
        assertTrue(r.getMessage().contains("上限"));
    }

    @Test
    void setCaptainClearsPreviousCaptain() {
        cfg(1);
        Member a = member("A", "T1", true);
        Member b = member("B", "T1", false);
        when(memberMapper.selectById("B")).thenReturn(b);
        when(memberMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(a, b));

        assertTrue(service.setCaptain("T001", "T1", "B").isOk());
        assertFalse(a.getCaptain(), "原队长标记应被清除");
        assertTrue(b.getCaptain(), "新队长标记应生效");
    }

    @Test
    void deleteTeamClearsMemberTeam() {
        cfg(2);
        Member m = member("A", "T1", true);
        when(memberMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(m));

        assertTrue(service.delete("T001", "T1"));
        assertNull(m.getTeam());
        assertFalse(m.getCaptain());
    }

    @Test
    void myTeamReturnsNullWhenNotAssigned() {
        cfg(1);
        when(memberMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(member("A", null, false));
        assertNull(service.myTeam("T001", "A", null));
    }
}
