package com.ninja.family.controller;

import com.ninja.family.common.R;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.DashboardService;
import com.ninja.family.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DashboardController {
    private final DashboardService dashboardService;
    private final PermissionService permissionService;

    @GetMapping("/dashboard")
    public R<DashboardService.FamilyDashboard> family() {
        permissionService.require("dashboard");
        return R.ok(dashboardService.family(VisitorContext.tenantId()));
    }

    @GetMapping("/admin/dashboard")
    public R<DashboardService.AdminDashboard> admin() {
        permissionService.require("dashboard");
        return R.ok(dashboardService.admin(VisitorContext.tenantId()));
    }

    @GetMapping("/me/overview")
    public R<DashboardService.MeOverview> meOverview() {
        return R.ok(dashboardService.meOverview(VisitorContext.tenantId(), VisitorContext.account()));
    }
}
