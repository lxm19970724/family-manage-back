package com.ninja.family.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Announcement;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.TenantConfig;
import com.ninja.family.mapper.AnnouncementMapper;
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

/** 深渊队长变动：真实换人发本队公告、默认文案 / 自定义文案、幂等不发重复公告 */
class CaptainNoticeTest {

    private AbyssScheduleService service;
    private MemberMapper memberMapper;
    private AnnouncementMapper announcementMapper;
    private TenantConfig cfg;
    private Member oldCaptain;
    private Member newCaptain;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        memberMapper = mock(MemberMapper.class);
        announcementMapper = mock(AnnouncementMapper.class);
        TenantConfigMapper configMapper = mock(TenantConfigMapper.class);
        cfg = new TenantConfig();
        cfg.setId("T1"); cfg.setTenantId("T1");
        TenantConfig.Team team = new TenantConfig.Team();
        team.setId("TT1"); team.setName("一队");
        cfg.setTeams(new ArrayList<>(List.of(team)));
        when(configMapper.selectById("T1")).thenReturn(cfg);

        oldCaptain = member("M1", "张三", true);
        newCaptain = member("M2", "李四", false);
        when(memberMapper.selectList(any(Wrapper.class))).thenAnswer(inv -> new ArrayList<>(List.of(oldCaptain, newCaptain)));
        when(memberMapper.selectById("M1")).thenReturn(oldCaptain);
        when(memberMapper.selectById("M2")).thenReturn(newCaptain);

        service = new AbyssScheduleService(configMapper, memberMapper, announcementMapper, new IdGenerator());
    }

    private static Member member(String id, String name, boolean captain) {
        Member m = new Member();
        m.setId(id); m.setTenantId("T1"); m.setNameDisplay(name);
        m.setTeam("TT1"); m.setCaptain(captain); m.setStatus("active");
        return m;
    }

    private Announcement captured() {
        ArgumentCaptor<Announcement> cap = ArgumentCaptor.forClass(Announcement.class);
        verify(announcementMapper, atLeastOnce()).insert(cap.capture());
        return cap.getValue();
    }

    @Test
    void defaultNoticePublishedToTeamOnly() {
        BizDtos.Result r = service.setCaptain("T1", "TT1", "M2", null, null);
        assertTrue(r.isOk());
        assertTrue(newCaptain.getCaptain());
        assertFalse(oldCaptain.getCaptain());

        Announcement a = captured();
        assertEquals("一队", cfg.getTeams().get(0).getName());
        assertEquals("一队队长变动通知", a.getTitle());
        assertTrue(a.getContent().contains("一队队长本周暂时调整为“李四”"));
        assertTrue(a.getContent().contains("由“李四”建深渊队伍"));
        assertTrue(a.getContent().contains("原队长：张三"));
        assertEquals("TT1", a.getTeamId());
        assertTrue(Boolean.TRUE.equals(a.getAuto()));
        assertEquals("published", a.getStatus());
        assertEquals("深渊排班", a.getTag());
    }

    @Test
    void customNoticeUsedVerbatim() {
        BizDtos.Result r = service.setCaptain("T1", "TT1", "M2", "本周调整", "一队本周由李四带队，请配合。");
        assertTrue(r.isOk());
        Announcement a = captured();
        assertEquals("本周调整", a.getTitle());
        assertEquals("一队本周由李四带队，请配合。", a.getContent());
        assertFalse(a.getContent().contains("原队长"));
    }

    @Test
    void sameCaptainIsIdempotentNoNotice() {
        // 目标已经是队长 → 不重复发公告
        when(memberMapper.selectById("M1")).thenReturn(oldCaptain);
        BizDtos.Result r = service.setCaptain("T1", "TT1", "M1", null, null);
        assertTrue(r.isOk());
        assertEquals("队长未变动", r.getMessage());
        verify(announcementMapper, never()).insert(any(Announcement.class));
    }

    @Test
    static void defaultContentMatchesRequirement() {
        assertEquals("一队队长本周暂时调整为“李四”，由“李四”建深渊队伍，望周知。",
                AbyssScheduleService.defaultNoticeContent("一队", "李四"));
    }
}
