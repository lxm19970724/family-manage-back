package com.ninja.family.controller;

import com.ninja.family.common.PageResult;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Member;
import com.ninja.family.security.AccessControl;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.MemberService;
import com.ninja.family.service.PermissionService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 租户管理员专用：任命族长。
 * 该角色不进入成员/战报/积分等家族内部管理接口，这里只提供候选人列表与族长任命。
 */
@RestController
@RequestMapping("/api/leader-appoint")
@RequiredArgsConstructor
public class LeaderAppointController {
    private final MemberService memberService;
    private final PermissionService permissionService;

    /** 可任命为族长的在家族成员（昵称、UID、当前身份） */
    @GetMapping("/candidates")
    public R<List<Candidate>> candidates(@RequestParam(required = false) String q) {
        permissionService.require(AccessControl.PAGE_LEADER_APPOINT);
        PageResult<Member> page = memberService.page(VisitorContext.tenantId(), q, null, "active", false, 1, 200);
        List<Candidate> list = page.getList().stream().map(m -> {
            Candidate c = new Candidate();
            c.setId(m.getId());
            c.setName(m.getNameDisplay() != null && !m.getNameDisplay().isBlank() ? m.getNameDisplay() : m.getName());
            c.setUid(m.getAccount());
            c.setIdentity(m.getTitle() != null && !m.getTitle().isBlank() ? m.getTitle() : m.getRole());
            return c;
        }).sorted((a, b) -> Integer.compare(leaderRank(a.getIdentity()), leaderRank(b.getIdentity())))
                .toList();
        return R.ok(list);
    }

    /**
     * 家族管理页：首次开通时上传家族成员表建档。
     * 复用成员差异导入服务，但鉴权限定为家族管理页，避免放大租户管理员的菜单权限。
     */
    @PostMapping("/import-diff")
    public R<BizDtos.Result> importDiff(@RequestBody BizDtos.ImportDiffReq req) {
        permissionService.require(AccessControl.PAGE_LEADER_APPOINT);
        return R.ok(memberService.importDiff(VisitorContext.tenantId(), req.getAddNames(), req.getRemoveIds(),
                req.getAllUids(), VisitorContext.account(), req.getFileName()));
    }

    /** 家族身份任命：支持族长/副族长/长老/荣誉身份/成员，权限由统一任命服务校验 */
    @PostMapping("/{memberId}")
    public R<BizDtos.Result> appoint(@PathVariable String memberId,
                                     @RequestBody(required = false) BizDtos.AppointReq req) {
        permissionService.require(AccessControl.PAGE_LEADER_APPOINT);
        // 传中文身份名，确保落库 title 显示为身份而非英文 role 码；空值兼容旧调用（默认族长）
        String identity = req == null || req.getRole() == null || req.getRole().isBlank()
                ? "族长" : req.getRole().trim();
        return R.ok(memberService.appoint(VisitorContext.tenantId(), memberId,
                identity, VisitorContext.role(), VisitorContext.account()));
    }

    /** 已任命的族长排在最前 */
    private static int leaderRank(String identity) {
        return "族长".equals(identity) || "leader".equals(identity) ? 0 : 1;
    }

    @Data
    public static class Candidate {
        private String id;
        private String name;
        private String uid;
        private String identity;
    }
}
