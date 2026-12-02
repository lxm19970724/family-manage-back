package com.ninja.family.service;

import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.AbyssReport;
import com.ninja.family.entity.Member;
import com.ninja.family.mapper.AbyssReportMapper;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.PointLedgerMapper;
import com.ninja.family.mapper.PointRuleMapper;
import com.ninja.family.mapper.SettledWeekMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** 战报文件名日期解析与同日重复上传覆盖 */
class AbyssReportDateTest {

    @Test
    void parsesCommonFileNames() {
        assertEquals(LocalDate.of(2026, 11, 27), AbyssService.parseReportDate("2026-11-27_深渊战报.xlsx"));
        assertEquals(LocalDate.of(2026, 11, 3), AbyssService.parseReportDate("2026_11_3 深渊战报.xlsx"));
        assertEquals(LocalDate.of(2026, 12, 1), AbyssService.parseReportDate("2026年12月01日_深渊战报.xlsx"));
    }

    @Test
    void ignoresNamesWithoutFullDate() {
        assertNull(AbyssService.parseReportDate("深渊挑战战绩表.xlsx"));
        assertNull(AbyssService.parseReportDate("abyss-2026-W46.xlsx"));
        assertNull(AbyssService.parseReportDate(null));
    }

    @Test
    void replacesOldReportWithSameFileNameDate() {
        AbyssReportMapper reportMapper = mock(AbyssReportMapper.class);
        SettledWeekMapper settledMapper = mock(SettledWeekMapper.class);
        PointRuleMapper ruleMapper = mock(PointRuleMapper.class);
        PointLedgerMapper ledgerMapper = mock(PointLedgerMapper.class);
        MemberMapper memberMapper = mock(MemberMapper.class);
        MemberService memberService = mock(MemberService.class);
        RuleEngineService ruleEngine = mock(RuleEngineService.class);
        AbyssService service = new AbyssService(reportMapper, settledMapper, ruleMapper, ledgerMapper,
                memberMapper, memberService, new IdGenerator(), ruleEngine);

        AbyssReport old = new AbyssReport();
        old.setId("AR1"); old.setTenantId("T1"); old.setFile("2026-11-27_深渊战报.xlsx");
        old.setDate("2026-12-01"); old.setWeek("2026-11"); old.setUploadedAt(LocalDateTime.now());
        when(reportMapper.selectList(any())).thenReturn(List.of(old));
        when(ledgerMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(memberMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(ruleMapper.selectList(any())).thenReturn(Collections.emptyList());
        Member m = new Member(); m.setId("M1"); m.setTenantId("T1"); m.setAccount("123456");
        m.setStatus("active"); m.setAccountStatus("active");
        when(memberService.findByAccount(eq("T1"), eq("123456"))).thenReturn(m);

        AbyssReport.AbyssRow row = new AbyssReport.AbyssRow();
        row.setRank(1); row.setUid("123456"); row.setName("测试成员"); row.setDamage(100L);
        BizDtos.AbyssImportReq req = new BizDtos.AbyssImportReq();
        req.setFile("2026-11-27_深渊战报_v2.xlsx");
        req.setDate("2026-12-02"); req.setWeek("2026-11");
        req.setRows(List.of(row));

        BizDtos.Result result = service.importReport("T1", req);
        assertTrue(result.isOk());
        assertTrue(result.getMessage().contains("同日旧战报已覆盖 1 份"), result.getMessage());
        verify(reportMapper).deleteBatchIds(List.of("AR1"));

        ArgumentCaptor<AbyssReport> captor = ArgumentCaptor.forClass(AbyssReport.class);
        verify(reportMapper).insert(captor.capture());
        assertEquals("2026-11-27", captor.getValue().getDate());
        assertEquals("2026-11-27", captor.getValue().getWeek());
        assertEquals("2026-11-27_深渊战报_v2.xlsx", captor.getValue().getFile());
    }
}
