package com.ninja.family.controller;

import com.ninja.family.common.PageResult;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.PointLedger;
import com.ninja.family.entity.PointRule;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.PermissionService;
import com.ninja.family.service.PointService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PointController {
    private final PointService pointService;
    private final PermissionService permissionService;

    @GetMapping("/point-rules")
    public R<List<PointRule>> rules() {
        return R.ok(pointService.rules(VisitorContext.tenantId()));
    }

    @PatchMapping("/point-rules/{ruleId}")
    public R<Boolean> toggleRule(@PathVariable String ruleId, @RequestBody BizDtos.RuleToggleReq req) {
        permissionService.require("rules");
        return R.ok(pointService.toggleRule(VisitorContext.tenantId(), ruleId, req.getEnabled()));
    }

    /** 家族管理新增/编辑加减分规则 */
    @PostMapping("/point-rules")
    public R<PointRule> saveRule(@RequestBody BizDtos.PointRuleReq req) {
        permissionService.require("rules");
        return R.ok(pointService.saveRule(VisitorContext.tenantId(), req));
    }

    @DeleteMapping("/point-rules/{ruleId}")
    public R<Boolean> deleteRule(@PathVariable String ruleId) {
        permissionService.require("rules");
        return R.ok(pointService.deleteRule(VisitorContext.tenantId(), ruleId));
    }

    @GetMapping("/points/ledger")
    public R<PageResult<PointLedger>> ledger(@RequestParam(required = false) String keyword,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "10") int size) {
        permissionService.require("points");
        return R.ok(pointService.ledger(VisitorContext.tenantId(), keyword, page, size));
    }

    @PostMapping("/points/adjust")
    public R<Map<String, Integer>> adjust(@RequestBody BizDtos.AdjustPointsReq req) {
        permissionService.require("points");
        int count = pointService.adjust(VisitorContext.tenantId(), req);
        return R.ok(Map.of("count", count));
    }

    @PostMapping("/points/ledger/check")
    public R<PointLedger> check(@RequestBody(required = false) BizDtos.AppointReq req) {
        permissionService.require("points");
        String memberId = VisitorContext.current() == null ? null : VisitorContext.current().getMemberId();
        return R.ok(pointService.checkLedger(VisitorContext.tenantId(), memberId, VisitorContext.account()));
    }
}
