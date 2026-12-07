package com.ninja.family.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.entity.GeoGeometry;
import com.ninja.family.entity.GeoRegion;
import com.ninja.family.entity.Member;
import com.ninja.family.mapper.GeoGeometryMapper;
import com.ninja.family.mapper.GeoRegionMapper;
import com.ninja.family.mapper.MemberMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 行政区 GeoJSON 下钻服务。
 * - regions/geometry 为公共静态数据，进程内缓存，DB 只在首次/未命中时读。
 * - stats 按成员 region_code 前 2/4/6 位聚合出省/市/区人数，只返回聚合值，不含成员身份信息；
 *   仅统计当前在册成员，已退出/已移除/账号停用的成员不计入。
 */
@Service
@RequiredArgsConstructor
public class GeoService {
    /** 未录入地区成员的聚合标识（非数字，避免与行政区 adcode 冲突） */
    public static final String UNASSIGNED_CODE = "unassigned";

    private final GeoRegionMapper regionMapper;
    private final GeoGeometryMapper geometryMapper;
    private final MemberMapper memberMapper;
    private final RegionCodeResolver codeResolver;

    private volatile List<GeoRegion> regionCache;
    private final Map<String, Object> geometryCache = new ConcurrentHashMap<>();
    private static final Object MISS = new Object();

    /** 全量行政区元数据（轻量，前端一次拉取缓存） */
    public List<GeoRegion> regions() {
        List<GeoRegion> cached = regionCache;
        if (cached != null) return cached;
        synchronized (this) {
            if (regionCache == null) {
                regionCache = regionMapper.selectList(Wrappers.lambdaQuery(GeoRegion.class).eq(GeoRegion::getEnabled, 1));
            }
            return regionCache;
        }
    }

    /** 按父级 adcode 取下级要素切片；不存在返回 null */
    public Object geometry(String adcode) {
        if (adcode == null || !adcode.matches("\\d{6}")) return null;
        Object cached = geometryCache.get(adcode);
        if (cached != null) return cached == MISS ? null : cached;
        GeoGeometry g = geometryMapper.selectById(adcode);
        Object value = (g == null || g.getGeojson() == null) ? MISS : g.getGeojson();
        geometryCache.put(adcode, value);
        return value == MISS ? null : value;
    }

    /** 地区人数聚合：按 level 对 region_code 取前 2/4/6 位分组，只返回 adcode + count */
    public List<RegionCount> stats(String tenantId, int level, String parent) {
        List<Member> members = memberMapper.selectList(
                Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId));
        // 直辖/特别行政区（京津沪渝港澳）在 geo 元数据里没有中间「市」一级：
        // 区直接挂在省级下（如 500112 渝北区 parent=500000、level=3）。
        // 若仍按普通省的 4 位市级聚合，会生成不存在的虚构码 500100，
        // 与切片里的真实区码 500112 对不上，表现为「省里有 1 人，下钻后全 0」。
        // 识别到这种结构后，市级下钻改为按完整 6 位区码聚合。
        boolean directDistricts = level == 2 && hasDirectDistrictChildren(parent);
        int len = level == 1 ? 2 : (level == 2 && !directDistricts) ? 4 : 6;
        // 父级过滤按当前聚合层级截取对应位数：
        // level=1(省聚合) 不过滤；level=2(市/直辖区的区聚合) 按省前 2 位；level=3(区聚合) 按市前 4 位。
        // 原实现用完整 6 位 parent 直接匹配 6 位 region_code，下钻后必然全部落空、人数全为 0。
        int parentLen = level == 1 ? 0 : level == 2 ? 2 : 4;
        String parentPrefix = null;
        if (parent != null && parent.length() >= parentLen) {
            String p = parent.substring(0, parentLen);
            if (!p.isEmpty()) parentPrefix = p;
        }
        Map<String, Long> grouped = new LinkedHashMap<>();
        long unassigned = 0;
        for (Member m : members) {
            // 已退出家族的成员不再属于当前分布，省/市/县以及「未录入」分组都不计入
            if (!isCurrentMember(m)) continue;
            String code = effectiveCode(m);
            // 未录入（或无法解析）地区的成员：单独计数，不落入任何行政区。
            if (code == null || code.isBlank()) {
                unassigned++;
                continue;
            }
            if (code.length() < len) continue;
            String key = code.substring(0, len);
            if (parentPrefix != null && !code.startsWith(parentPrefix)) continue;
            grouped.merge(key, 1L, Long::sum);
        }
        List<RegionCount> result = new ArrayList<>();
        grouped.forEach((k, v) -> {
            // 省/普通市补零成 6 位 adcode；直辖区的区本身已是 6 位真实编码，直接输出
            String adcode = level == 1 ? k + "0000" : (len == 6 ? k : k + "00");
            result.add(new RegionCount(adcode, v));
        });
        // 未录入人数只在全国视角(level=1)暴露：下钻到省市县后这批人无法归属到具体地区，
        // 若在每级都返回会导致同一批人在每个行政区重复统计。用非数字 adcode 供前端识别。
        if (level == 1 && unassigned > 0) {
            result.add(new RegionCount(UNASSIGNED_CODE, unassigned));
        }
        return result;
    }

    /**
     * 判断某个省级 parent 的下级是否为「直挂区」（京津沪渝港澳）：
     * 元数据里直接存在 parentAdcode=parent 且 level=3 的要素，且没有 level=2 的市级要素。
     */
    private boolean hasDirectDistrictChildren(String parent) {
        if (parent == null || !parent.matches("\\d{6}")) return false;
        boolean hasDistrict = false;
        for (GeoRegion r : regions()) {
            if (!parent.equals(r.getParentAdcode())) continue;
            if (r.getLevel() == null) continue;
            if (r.getLevel() == 2) return false;
            if (r.getLevel() == 3) hasDistrict = true;
        }
        return hasDistrict;
    }

    /**
     * 取成员有效地区编码。优先用 region_code；
     * 早期录入的成员只有省/市/区文本、region_code 为空，按文本解析补齐，
     * 这样历史数据无需重新保存即可计入地图统计。
     */
    private String effectiveCode(Member m) {
        String code = m.getRegionCode();
        if (code != null && !code.isBlank()) return code;
        return codeResolver.resolve(m.getProvince(), m.getCity(), m.getDistrict());
    }

    /** 当前在册成员：与 MemberService 的在职判定保持一致（status 为空按在册处理） */
    private boolean isCurrentMember(Member m) {
        String status = m.getStatus();
        if ("left".equals(status) || "removed".equals(status)) return false;
        return !"inactive".equals(m.getAccountStatus());
    }

    /** 清除缓存（导入数据后调用） */
    public void clearCache() {
        regionCache = null;
        geometryCache.clear();
    }

    @Data
    public static class RegionCount {
        private final String adcode;
        private final long count;
    }
}
