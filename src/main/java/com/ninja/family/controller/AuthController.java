package com.ninja.family.controller;

import com.ninja.family.common.R;
import com.ninja.family.dto.AuthDtos;
import com.ninja.family.entity.FamilyUser;
import com.ninja.family.entity.Member;
import com.ninja.family.security.TokenUtil;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.AuthService;
import com.ninja.family.service.RegionGuardService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final TokenUtil tokenUtil;
    private final RegionGuardService regionGuard;

    @PostMapping("/login")
    public R<AuthDtos.LoginVO> login(@Valid @RequestBody AuthDtos.LoginReq req) {
        return R.ok(authService.login(req));
    }

    @GetMapping("/me")
    public R<AuthDtos.MeVO> me() {
        FamilyUser u = authService.findByAccount(VisitorContext.account());
        AuthDtos.MeVO vo = new AuthDtos.MeVO();
        if (u != null) {
            vo.setAccount(u.getAccount());
            vo.setName(u.getName());
            vo.setFamilyName(authService.resolveFamilyName(u));
            vo.setRole(u.getRole());
            vo.setIdentity(authService.resolveIdentity(u));
            vo.setTenantId(u.getTenantId());
            vo.setMemberId(u.getMemberId());
            vo.setStatus(u.getStatus());
            Member member = regionGuard.findMember(u.getTenantId(), u.getAccount(), u.getMemberId());
            vo.setAvatar(member == null ? null : member.getAvatar());
        } else {
            vo.setAccount(VisitorContext.account());
            vo.setRole(VisitorContext.role());
            vo.setTenantId(VisitorContext.tenantId());
        }
        RegionGuardService.RegionStatus region = regionGuard.status(
                u != null ? u.getTenantId() : VisitorContext.tenantId(), VisitorContext.account());
        vo.setRegionCompleted(region.isRegionCompleted());
        vo.setDistributedAccount(region.isDistributedAccount());
        vo.setRegionRequired(region.isRegionRequired());
        return R.ok(vo);
    }

    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            tokenUtil.revoke(auth.substring(7));
        }
        return R.ok();
    }

    @GetMapping("/health")
    public R<String> health() {
        return R.ok("UP");
    }
}
