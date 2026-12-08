package com.ninja.family.controller;

import com.ninja.family.common.BusinessException;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.AbyssReport;
import com.ninja.family.entity.TenantConfig;
import com.ninja.family.security.LoginUser;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.AbyssScheduleService;
import com.ninja.family.service.AbyssService;
import com.ninja.family.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AbyssController {
    private final AbyssService abyssService;
    private final AbyssScheduleService scheduleService;
    private final PermissionService permissionService;

    // ---- 深渊排班：管理端（leader/vice/elder 才有 abyss 页面权限，member/admin 一律 403） ----

    @GetMapping("/abyss/teams")
    public R<List<AbyssScheduleService.TeamView>> teams() {
        permissionService.require("abyss");
        return R.ok(scheduleService.teams(VisitorContext.tenantId()));
    }

    /** 成员端只读：仅返回自己所在队伍及队长，不挂 abyss 权限 */
    @GetMapping("/abyss/my-team")
    public R<AbyssScheduleService.TeamView> myTeam() {
        return R.ok(scheduleService.myTeam(VisitorContext.tenantId(),
                VisitorContext.account(), VisitorContext.memberId()));
    }

    @PostMapping("/abyss/teams")
    public R<TenantConfig.Team> addTeam(@RequestBody BizDtos.TeamReq req) {
        permissionService.require("abyss");
        return R.ok(scheduleService.add(VisitorContext.tenantId(), req));
    }

    @PatchMapping("/abyss/teams/{teamId}")
    public R<TenantConfig.Team> updateTeam(@PathVariable String teamId, @RequestBody BizDtos.TeamReq req) {
        permissionService.require("abyss");
        return R.ok(scheduleService.update(VisitorContext.tenantId(), teamId, req));
    }

    @DeleteMapping("/abyss/teams/{teamId}")
    public R<BizDtos.Result> deleteTeam(@PathVariable String teamId) {
        permissionService.require("abyss");
        return R.ok(BizDtos.Result.of(scheduleService.delete(VisitorContext.tenantId(), teamId), "队伍已删除"));
    }

    @PostMapping("/abyss/teams/{teamId}/members")
    public R<BizDtos.Result> assignMembers(@PathVariable String teamId, @RequestBody BizDtos.TeamAssignReq req) {
        permissionService.require("abyss");
        return R.ok(scheduleService.assign(VisitorContext.tenantId(), teamId, req == null ? null : req.getMemberIds()));
    }

    /** 清空队伍成员：保留队伍，仅移除全部成员的队伍归属与队长标记 */
    @DeleteMapping("/abyss/teams/{teamId}/members")
    public R<BizDtos.Result> clearMembers(@PathVariable String teamId) {
        permissionService.require("abyss");
        return R.ok(scheduleService.clearMembers(VisitorContext.tenantId(), teamId));
    }

    @PostMapping("/abyss/teams/{teamId}/captain")
    public R<BizDtos.Result> setCaptain(@PathVariable String teamId, @RequestBody BizDtos.TeamCaptainReq req) {
        // 家族管理走 abyss 权限强制指定；普通成员仅允许「本队现任队长」本人转让
        LoginUser me = VisitorContext.current();
        if (me == null) throw new BusinessException(4010, 401, "未登录");
        if (permissionService.can(me, "abyss")) {
            permissionService.require("abyss");
        } else {
            scheduleService.assertCaptainTransferAllowed(
                    me.getTenantId(), teamId, me.getAccount(), me.getMemberId());
        }
        return R.ok(scheduleService.setCaptain(VisitorContext.tenantId(), teamId,
                req == null ? null : req.getMemberId(),
                req == null ? null : req.getNoticeTitle(),
                req == null ? null : req.getNoticeContent()));
    }

    @GetMapping("/abyss/reports/latest")
    public R<AbyssReport> latest() {
        return R.ok(abyssService.latest(VisitorContext.tenantId()));
    }

    /** 战报历史（家族管理员可切换查看）；普通成员无 records 权限，仅能看 latest 最近一期 */
    @GetMapping("/abyss/reports")
    public R<List<AbyssReport>> reports() {
        permissionService.require("records");
        return R.ok(abyssService.list(VisitorContext.tenantId()));
    }

    /** 成员端：本人各期深渊战报（每期仅返回本人一行，不泄露他人数据） */
    @GetMapping("/me/abyss-reports")
    public R<List<AbyssReport>> myReports() {
        permissionService.require("my-records");
        return R.ok(abyssService.myReports(VisitorContext.tenantId(), VisitorContext.account()));
    }

    @PostMapping("/abyss/reports/import")
    public R<BizDtos.Result> importReport(@RequestBody BizDtos.AbyssImportReq req) {
        permissionService.require("records");
        return R.ok(abyssService.importReport(VisitorContext.tenantId(), req));
    }

    /** 家族管理为战报行设置出勤标记（请假 / 未请假 / 清除），仅影响预警展示拆分，不改变积分 */
    @PatchMapping("/abyss/reports/{reportId}/leave-mark")
    public R<AbyssReport> setLeaveMark(@PathVariable String reportId, @RequestBody BizDtos.LeaveMarkReq req) {
        permissionService.require("records");
        return R.ok(abyssService.setLeaveMark(VisitorContext.tenantId(), reportId,
                req == null ? null : req.getUid(),
                req == null ? null : req.getMark(),
                req == null ? null : req.getOperator()));
    }

    @GetMapping("/abyss/settlements/{week}")
    public R<Map<String, Boolean>> settled(@PathVariable String week) {
        return R.ok(Map.of("settled", abyssService.isWeekSettled(VisitorContext.tenantId(), week)));
    }

    @PostMapping("/abyss/settle")
    public R<AbyssService.SettleResult> settle(@RequestBody BizDtos.SettleReq req) {
        permissionService.require("records");
        return R.ok(abyssService.settle(VisitorContext.tenantId(), req));
    }
}
