package com.ninja.family.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.ninja.family.entity.GeoRegion;
import com.ninja.family.entity.Member;
import com.ninja.family.mapper.GeoRegionMapper;
import com.ninja.family.mapper.MemberMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 地区补录：入库 adcode 直写 region_code，并校验省市归属防篡改 */
class RegionCodeWriteTest {

    private RegionService service;
    private MemberMapper memberMapper;

    private static GeoRegion region(String code, String parent, int level, String name, String shortName) {
        GeoRegion r = new GeoRegion();
        r.setAdcode(code); r.setParentAdcode(parent); r.setLevel(level);
        r.setName(name); r.setShortName(shortName);
        return r;
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        memberMapper = mock(MemberMapper.class);
        GeoRegionMapper geoMapper = mock(GeoRegionMapper.class);
        // Mockito inline 在 JDK25 下不能 mock 某些服务类，这里用真实解析器 + ReflectionTestUtils 替换树缓存
        service = new RegionService(memberMapper, new RegionCodeResolver(geoMapper), geoMapper);

        List<GeoRegion> allRegions = List.of(
                region("500000", "100000", 1, "重庆市", "重庆"),
                region("500112", "500000", 3, "渝北区", "渝北区"),
                region("430000", "100000", 1, "湖南省", "湖南"),
                region("430100", "430000", 2, "长沙市", "长沙"),
                region("430102", "430100", 3, "芙蓉区", "芙蓉区"));
        when(geoMapper.selectList(any(Wrapper.class))).thenReturn(allRegions);
        when(geoMapper.selectById(any())).thenAnswer(inv -> {
            String code = inv.getArgument(0);
            return allRegions.stream().filter(r -> code.equals(r.getAdcode())).findFirst().orElse(null);
        });
        // 绕过离线 region-tree 校验：用反射替换 tree 缓存（tree 是 volatile 私有字段）
        ReflectionTestUtils.setField(service, "tree", List.of(
                node("重庆市", node("市辖区", node("渝北区"))),
                node("湖南省", node("长沙市", node("芙蓉区")))));
    }

    private static RegionService.RegionNode node(String name, RegionService.RegionNode... children) {
        RegionService.RegionNode n = new RegionService.RegionNode();
        n.setName(name);
        n.setChildren(List.of(children));
        return n;
    }

    @Test
    void municipalityAdcodeWrittenDirectly() {
        Member m = new Member();
        m.setId("M1"); m.setTenantId("T1");
        when(memberMapper.selectById("M1")).thenReturn(m);

        assertTrue(service.updateMyRegion("T1", "M1", "重庆市", "市辖区", "渝北区", "500112"));
        assertEquals("500112", m.getRegionCode());
    }

    @Test
    void normalProvinceAdcodeWrittenDirectly() {
        Member m = new Member();
        m.setId("M2"); m.setTenantId("T1");
        when(memberMapper.selectById("M2")).thenReturn(m);

        assertTrue(service.updateMyRegion("T1", "M2", "湖南省", "长沙市", "芙蓉区", "430102"));
        assertEquals("430102", m.getRegionCode());
    }

    @Test
    void mismatchedAdcodeFallsBackToTextResolution() {
        Member m = new Member();
        m.setId("M3"); m.setTenantId("T1");
        when(memberMapper.selectById("M3")).thenReturn(m);

        // 传湖南的 code 却填重庆文本 → 校验不通过，回退文本解析出 500112
        assertTrue(service.updateMyRegion("T1", "M3", "重庆市", "市辖区", "渝北区", "430102"));
        assertEquals("500112", m.getRegionCode());
    }

    @Test
    void invalidAdcodeFallsBackToTextResolution() {
        Member m = new Member();
        m.setId("M4"); m.setTenantId("T1");
        when(memberMapper.selectById("M4")).thenReturn(m);

        assertTrue(service.updateMyRegion("T1", "M4", "湖南省", "长沙市", "芙蓉区", "not-a-code"));
        assertEquals("430102", m.getRegionCode());
    }
}
