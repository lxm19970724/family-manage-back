package com.ninja.family.service;

import com.ninja.family.entity.GeoRegion;
import com.ninja.family.entity.Member;
import com.ninja.family.mapper.GeoRegionMapper;
import com.ninja.family.mapper.MemberMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/** 省市区县校验。地区树从资源 region-tree.json 加载；校验省/市/区三级父子关系。 */
@Service
@RequiredArgsConstructor
public class RegionService {
    private final MemberMapper memberMapper;
    private final RegionCodeResolver codeResolver;
    private final GeoRegionMapper geoRegionMapper;

    @Data
    public static class RegionNode {
        private String name;
        private List<RegionNode> children;
    }

    private volatile List<RegionNode> tree;

    public List<RegionNode> tree() {
        if (tree == null) {
            synchronized (this) {
                if (tree == null) {
                    try (var in = getClass().getResourceAsStream("/region-tree.json")) {
                        if (in == null) { tree = List.of(); }
                        else {
                            com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
                            tree = om.readValue(in, new com.fasterxml.jackson.core.type.TypeReference<List<RegionNode>>() {});
                        }
                    } catch (Exception e) {
                        tree = List.of();
                    }
                }
            }
        }
        return tree;
    }

    public boolean isValid(String province, String city, String district) {
        if (province == null || province.isBlank() || city == null || city.isBlank() || district == null || district.isBlank()) return false;
        RegionNode p = tree().stream().filter(n -> province.equals(n.getName())).findFirst().orElse(null);
        if (p == null || p.getChildren() == null) return false;
        // 兼容历史数据：直辖市旧城市名等于省名（如 上海市/上海市），映射到现行「市辖区」
        final String canonicalCity = (city.equals(province) && !p.getChildren().isEmpty())
                ? p.getChildren().get(0).getName()
                : city;
        RegionNode c = p.getChildren().stream().filter(n -> canonicalCity.equals(n.getName())).findFirst().orElse(null);
        if (c == null || c.getChildren() == null) return false;
        return c.getChildren().stream().anyMatch(n -> district.equals(n.getName()));
    }

    @Transactional
    public boolean updateMyRegion(String tenantId, String memberId, String province, String city, String district) {
        return updateMyRegion(tenantId, memberId, province, city, district, null);
    }

    /**
     * 保存地区。regionCode 非空时以「入库行政区元数据」为准直写 6 位 adcode（补录选择器来自 geo 树，
     * 不再走文本反查）；仅当 code 缺失/非法时才回退旧文本解析，兼容老客户端调用。
     */
    @Transactional
    public boolean updateMyRegion(String tenantId, String memberId, String province, String city,
                                  String district, String regionCode) {
        if (!isValid(province, city, district)) return false;
        Member m = memberMapper.selectById(memberId);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        m.setProvince(province);
        m.setCity(city);
        m.setDistrict(district);
        // 地图聚合按 6 位 region_code 统计：优先用选择器给出的权威 adcode，校验其属于省/市且为末级区
        String code = validRegionCode(regionCode, province, city)
                ? regionCode
                : codeResolver.resolve(province, city, district);
        if (code != null) m.setRegionCode(code);
        if (m.getSource() != null) {
            m.getSource().put("province", "synthetic");
            m.getSource().put("city", "synthetic");
            m.getSource().put("district", "synthetic");
        }
        memberMapper.updateById(m);
        return true;
    }

    /** 校验前端传入的 adcode 必须存在、为末级（level=3）、且与所选省/市对得上，防止篡改绕过文本校验 */
    private boolean validRegionCode(String code, String province, String city) {
        if (code == null || !code.matches("\\d{6}")) return false;
        GeoRegion region = geoRegionMapper.selectById(code);
        if (region == null || region.getLevel() == null || region.getLevel() != 3) return false;

        // 省：由编码前 2 位定位，名称以入库元数据为准（兼容全称/简称）
        String provinceCode = code.substring(0, 2) + "0000";
        GeoRegion p = geoRegionMapper.selectById(provinceCode);
        if (p == null || !nameMatches(p, province)) return false;

        // 市：区的 parent 是省级（直辖市直挂区）时跳过；否则校验 parent 市名与所选城市一致
        if (region.getParentAdcode() != null && !provinceCode.equals(region.getParentAdcode())) {
            GeoRegion parentCity = geoRegionMapper.selectById(region.getParentAdcode());
            if (parentCity == null || !nameMatches(parentCity, city)) return false;
        }
        return true;
    }

    private static boolean nameMatches(GeoRegion region, String name) {
        if (name == null || name.isBlank() || region == null) return false;
        String full = region.getName();
        String shortName = region.getShortName();
        return name.equals(full) || name.equals(shortName) || full.equals(name) || shortName.equals(name);
    }
}
