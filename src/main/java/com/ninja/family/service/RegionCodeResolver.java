package com.ninja.family.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.entity.GeoRegion;
import com.ninja.family.mapper.GeoRegionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 省 / 市 / 区县名称 → 6 位行政区划码解析器。
 *
 * <p>成员保存地区时只提交文本（省 / 市 / 区县），而地图聚合按 6 位 region_code 统计。
 * 本组件把文本翻译成权威 adcode，保证两条链路数据一致。</p>
 *
 * <p>按 level + parent 做精确匹配，避免全国同名区县（如多个「城中区」）串台；
 * 兼容直辖市历史城市名（城市名等于省名时映射到「市辖区」）。</p>
 */
@Component
@RequiredArgsConstructor
public class RegionCodeResolver {
    private final GeoRegionMapper regionMapper;

    private volatile Map<String, String> nameToCode;

    /**
     * 把省 / 市 / 区县三级名称解析为最细一级的 6 位 adcode。
     * 任一级匹配不到时退化为已匹配到的上级编码（省级 → 市级 → 区级），
     * 全不匹配返回 null（调用方保持 region_code 为空，不写脏数据）。
     */
    public String resolve(String province, String city, String district) {
        if (province == null || province.isBlank()) return null;
        Map<String, String> index = index();

        String pCode = index.get(key(1, "100000", province));
        if (pCode == null) return null;
        if (city == null || city.isBlank()) return pCode;

        // 直辖市历史数据：城市名等于省名（北京市/北京市），映射到现行「市辖区」
        String cityName = city;
        if (province.equals(city)) {
            String canonical = index.get(key(2, pCode, "市辖区"));
            if (canonical != null) cityName = "市辖区";
        }
        String cCode = index.get(key(2, pCode, cityName));
        if (cCode == null) {
            // 直辖市在 geo 元数据里没有中间「市」这一级：区直接挂在省级下，
            // 但 level 仍标 3（如东城区 110101 / parent=110000 / level=3）。
            // 前端地区树却是三级（省 → 市辖区 → 区），这里按 parent=省级 直接命中区名。
            if (district != null && !district.isBlank()) {
                String direct = index.get(key(3, pCode, district));
                if (direct != null) return direct;
            }
            return pCode;
        }
        if (district == null || district.isBlank()) return cCode;

        String dCode = index.get(key(3, cCode, district));
        return dCode != null ? dCode : cCode;
    }

    private static String key(int level, String parent, String name) {
        return level + ":" + parent + ":" + normalize(name);
    }

    private static String normalize(String name) {
        return name == null ? "" : name.trim().replaceAll("\\s+", "");
    }

    private Map<String, String> index() {
        Map<String, String> cached = nameToCode;
        if (cached != null) return cached;
        synchronized (this) {
            if (nameToCode == null) {
                List<GeoRegion> regions = regionMapper.selectList(
                        Wrappers.lambdaQuery(GeoRegion.class).eq(GeoRegion::getEnabled, 1));
                Map<String, String> map = new HashMap<>();
                if (regions != null) {
                    for (GeoRegion r : regions) {
                        if (r.getAdcode() == null || r.getLevel() == null) continue;
                        String parent = r.getParentAdcode() == null ? "100000" : r.getParentAdcode();
                        put(map, key(r.getLevel(), parent, r.getName()), r.getAdcode());
                        if (r.getShortName() != null && !r.getShortName().isBlank()) {
                            put(map, key(r.getLevel(), parent, r.getShortName()), r.getAdcode());
                        }
                    }
                }
                nameToCode = map;
            }
            return nameToCode;
        }
    }

    private static void put(Map<String, String> map, String key, String code) {
        map.putIfAbsent(key, code);
    }
}
