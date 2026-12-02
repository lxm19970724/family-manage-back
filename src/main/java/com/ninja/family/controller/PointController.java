package com.ninja.family.controller;

import com.ninja.family.common.PageResult;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.PointLedger;
import com.ninja.family.entity.PointRule;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.PermissionService;
import com.ninja.family.service.PointService;
import com.ninja.family.service.RuleEngineService;
import com.ninja.family.service.AbyssService;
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
    private final RuleEngineService ruleEngine;
    private final AbyssService abyssService;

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

    /** 规则试算：按当前战报模拟命中，不写库 */
    @PostMapping("/point-rules/{ruleId}/dry-run")
    public R<RuleEngineService.DryRunResult> dryRun(@PathVariable String ruleId) {
        permissionService.require("rules");
        String tenantId = VisitorContext.tenantId();
        var report = abyssService.latest(tenantId);
        var ctx = ruleEngine.buildContext(tenantId, "DRY_RUN", report, VisitorContext.account());
        return R.ok(ruleEngine.dryRun(tenantId, ruleId, ctx));
    }

    @GetMapping("/points/ledger")
    public R<PageResult<PointLedger>> ledger(@RequestParam(required = false) String keyword,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "10") int size) {
        permissionService.require("points");
        return R.ok(pointService.ledger(VisitorContext.tenantId(), keyword, page, size));
    }

    /** 成员本人积分流水：无需 points 权限，仅返回登录人的记录 */
    @GetMapping("/me/point-ledger")
    public R<PageResult<PointLedger>> myLedger(@RequestParam(required = false) String keyword,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "50") int size) {
        String memberId = VisitorContext.current() == null ? null : VisitorContext.current().getMemberId();
        return R.ok(pointService.ledger(VisitorContext.tenantId(), memberId, keyword, page, size));
    }

    /** 成员本人对手动减分流水发起申诉（理由 + 凭证图片） */
    @PostMapping("/me/point-ledger/{ledgerId}/appeal")
    public R<PointLedger> appeal(@PathVariable String ledgerId, @RequestBody BizDtos.LedgerAppealReq req) {
        String memberId = VisitorContext.current() == null ? null : VisitorContext.current().getMemberId();
        return R.ok(pointService.appeal(VisitorContext.tenantId(), memberId, ledgerId, req));
    }

    /** 管理端：手动减分流水申诉列表 */
    @GetMapping("/point-ledger/appeals")
    public R<List<PointLedger>> appeals(@RequestParam(defaultValue = "appealed") String status) {
        permissionService.require("points");
        return R.ok(pointService.appeals(VisitorContext.tenantId(), status));
    }

    /** 管理端：审核手动减分流水的申诉 */
    @PostMapping("/point-ledger/appeals/{ledgerId}/review")
    public R<PointLedger> reviewAppeal(@PathVariable String ledgerId,
                                       @RequestBody BizDtos.LedgerAppealReviewReq req) {
        permissionService.require("points");
        return R.ok(pointService.reviewAppeal(VisitorContext.tenantId(), ledgerId, req));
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
