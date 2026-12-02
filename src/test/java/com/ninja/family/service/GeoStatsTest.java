package com.ninja.family.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.ninja.family.entity.GeoRegion;
import com.ninja.family.entity.Member;
import com.ninja.family.mapper.GeoGeometryMapper;
import com.ninja.family.mapper.GeoRegionMapper;
import com.ninja.family.mapper.MemberMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 地区人数聚合：直辖市「省级直挂区」结构下钻人数不丢失 */
class GeoStatsTest {

    private GeoService service;
    private MemberMapper memberMapper;
    private GeoRegionMapper regionMapper;

    private static GeoRegion region(String code, String parent, int level) {
        GeoRegion r = new GeoRegion();
        r.setAdcode(code); r.setParentAdcode(parent); r.setLevel(level);
        r.setName(code); r.setEnabled(1);
        return r;
    }

    private static Member member(String code) {
        Member m = new Member();
        m.setTenantId("T1"); m.setRegionCode(code);
        return m;
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        memberMapper = mock(MemberMapper.class);
        regionMapper = mock(GeoRegionMapper.class);
        when(memberMapper.selectList(any(Wrapper.class))).thenAnswer(inv -> List.of(
                member("500112"),        // 重庆 · 渝北区
                member("430102"),        // 湖南 · 芙蓉区
                member("500103")));      // 重庆 · 渝中区
        when(regionMapper.selectList(any(Wrapper.class))).thenAnswer(inv -> List.of(
                region("100000", "100000", 0),
                region("110000", "100000", 1), region("120000", "100000", 1),
                region("310000", "100000", 1), region("500000", "100000", 1),
                region("430000", "100000", 1),
                region("110101", "110000", 3), region("500103", "500000", 3),
                region("500112", "500000", 3),
                region("430100", "430000", 2)));
        // 用真实解析器（成员已带 region_code，不会触发回退解析；避免 JDK 25 + Mockito 的 mock 限制）
        RegionCodeResolver resolver = new RegionCodeResolver(regionMapper);
        service = new GeoService(regionMapper, mock(GeoGeometryMapper.class), memberMapper, resolver);
    }

    private Map<String, Long> counts(String parent, int level) {
        return service.stats("T1", level, parent).stream()
                .collect(Collectors.toMap(GeoService.RegionCount::getAdcode, GeoService.RegionCount::getCount));
    }

    @Test
    void provinceLevelAggregatesByTwoDigits() {
        Map<String, Long> m = counts("100000", 1);
        assertEquals(2L, m.get("500000"));
        assertEquals(1L, m.get("430000"));
    }

    @Test
    void municipalityDrillUsesRealDistrictCodes() {
        // 重庆没有市级中间层，下钻必须返回真实 6 位区码，不能是虚构的 500100
        Map<String, Long> m = counts("500000", 2);
        assertEquals(1L, m.get("500112"));
        assertEquals(1L, m.get("500103"));
        assertNull(m.get("500100"));
    }

    @Test
    void normalProvinceDrillStillUsesCityCodes() {
        // 普通省仍按 4 位市级聚合：430102（芙蓉区）→ 430100（长沙市）
        Map<String, Long> m = counts("430000", 2);
        assertEquals(1L, m.get("430100"));
        assertNull(m.get("430102"));
    }

    @Test
    void districtLevelAggregatesByFullCode() {
        // 从长沙市（430100）下钻到区县：芙蓉区 430102 按完整 6 位输出
        Map<String, Long> m = counts("430100", 3);
        assertEquals(1L, m.get("430102"));
        assertNull(m.get("430100"));
    }
}
