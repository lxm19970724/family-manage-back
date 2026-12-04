package com.ninja.family.controller;

import com.ninja.family.common.PageResult;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Member;
import com.ninja.family.security.AccessControl;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.AbyssService;
import com.ninja.family.service.MemberService;
import com.ninja.family.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MemberController {
    private final MemberService memberService;
    private final PermissionService permissionService;
    private final AbyssService abyssService;

    @GetMapping("/members")
    public R<PageResult<Member>> page(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) String role,
                                      @RequestParam(required = false) String status,
                                      @RequestParam(defaultValue = "false") boolean pointsDesc,
                                      @RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "10") int size) {
        permissionService.require("members");
        return R.ok(memberService.page(VisitorContext.tenantId(), q, role, status, pointsDesc, page, size));
    }

    /** 管理职位名额使用情况（副族长/长老当前人数与上限） */
    @GetMapping("/members/role-limits")
    public R<Map<String, Object>> roleLimits() {
        permissionService.require("members");
        return R.ok(memberService.roleLimitStatus(VisitorContext.tenantId()));
    }

    /** 成员管理页出勤预警：按请假自动扣分规则口径统计本月请假次数（未参与 / 混三） */
    @GetMapping("/members/attendance-warnings")
    public R<List<AbyssService.AttendanceWarning>> attendanceWarnings() {
        permissionService.require("members");
        return R.ok(abyssService.attendanceWarnings(VisitorContext.tenantId()));
    }

    /** 成员累计出勤档案：只读，跨月汇总请假 / 未请假 / 未标记明细 */
    @GetMapping("/members/{memberId}/attendance-history")
    public R<AbyssService.AttendanceHistory> attendanceHistory(@PathVariable String memberId) {
        permissionService.require("members");
        return R.ok(abyssService.attendanceHistory(VisitorContext.tenantId(), memberId));
    }

    @GetMapping("/members/{memberId}")
    public R<Member> get(@PathVariable String memberId) {
        return R.ok(memberService.get(VisitorContext.tenantId(), memberId));
    }

    /** 当前登录成员的完整档案，替代前端 find(account)/兜底 UID */
    @GetMapping("/me")
    public R<Member> me() {
        Member m = memberService.findByAccount(VisitorContext.tenantId(), VisitorContext.account());
        if (m == null && VisitorContext.current() != null && VisitorContext.current().getMemberId() != null) {
            m = memberService.get(VisitorContext.tenantId(), VisitorContext.current().getMemberId());
        }
        return R.ok(m);
    }

    @PostMapping("/members/{memberId}/appoint")
    public R<BizDtos.Result> appoint(@PathVariable String memberId, @RequestBody BizDtos.AppointReq req) {
        permissionService.require("members");
        return R.ok(memberService.appoint(VisitorContext.tenantId(), memberId, req.getRole(), VisitorContext.role(), req.getOperator()));
    }

    /** 族长转让：仅 leader 可调用；服务端强制校验操作人角色，防止越权 */
    @PostMapping("/members/{memberId}/transfer-leader")
    public R<BizDtos.Result> transferLeader(@PathVariable String memberId) {
        permissionService.require("members");
        if (!AccessControl.ROLE_LEADER.equals(VisitorContext.role())) {
            return R.ok(BizDtos.Result.of(false, "只有族长可以转让族长位置"));
        }
        return R.ok(memberService.transferLeader(VisitorContext.tenantId(), memberId,
                VisitorContext.role(), VisitorContext.account()));
    }

    @PostMapping("/members/{memberId}/title")
    public R<BizDtos.Result> grantTitle(@PathVariable String memberId, @RequestBody BizDtos.TitleReq req) {
        permissionService.require("members");
        return R.ok(memberService.grantTitle(VisitorContext.tenantId(), memberId, req.getTitle(),
                VisitorContext.role(), req.getOperator()));
    }

    @PostMapping("/members/import-diff")
    public R<BizDtos.Result> importDiff(@RequestBody BizDtos.ImportDiffReq req) {
        permissionService.require("members");
        return R.ok(memberService.importDiff(VisitorContext.tenantId(), req.getAddNames(), req.getRemoveIds(),
                req.getAllUids(), req.getOperator(), req.getFileName()));
    }
}
