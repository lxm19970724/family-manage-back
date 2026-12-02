package com.ninja.family.controller;

import com.ninja.family.common.R;
import com.ninja.family.entity.GeoRegion;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.GeoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 行政区 GeoJSON 三级下钻接口（登录用户可读，数据为公共行政区划，不含成员身份） */
@RestController
@RequestMapping("/api/geo")
@RequiredArgsConstructor
public class GeoController {
    private final GeoService geoService;

    /** 全量行政区元数据（省/市/区树 + 中心点），前端一次拉取缓存 */
    @GetMapping("/regions")
    public R<List<GeoRegion>> regions() {
        return R.ok(geoService.regions());
    }

    /** 按父级 adcode 取下级要素 GeoJSON 切片，如 440000 → 广东各地市 */
    @GetMapping("/map/{adcode}")
    public R<Object> map(@PathVariable String adcode) {
        return R.ok(geoService.geometry(adcode));
    }

    /** 地区人数聚合（只返回 adcode + count，无成员身份） */
    @GetMapping("/stats")
    public R<List<GeoService.RegionCount>> stats(
            @RequestParam(defaultValue = "1") int level,
            @RequestParam(required = false) String parent) {
        int safeLevel = Math.max(1, Math.min(3, level));
        return R.ok(geoService.stats(VisitorContext.tenantId(), safeLevel, parent));
    }
}
