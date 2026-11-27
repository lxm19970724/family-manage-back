package com.ninja.family.controller;

import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.RegionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProfileController {
    private final RegionService regionService;

    @GetMapping("/region/tree")
    public R<java.util.List<RegionService.RegionNode>> regionTree() {
        return R.ok(regionService.tree());
    }

    @PutMapping("/me/region")
    public R<Map<String, Boolean>> updateRegion(@RequestBody BizDtos.RegionReq req) {
        String memberId = VisitorContext.current().getMemberId();
        boolean ok = regionService.updateMyRegion(VisitorContext.tenantId(), memberId,
                req.getProvince(), req.getCity(), req.getDistrict());
        return R.ok(Map.of("ok", ok));
    }
}
