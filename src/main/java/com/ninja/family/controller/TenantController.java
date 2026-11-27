package com.ninja.family.controller;

import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.*;
import com.ninja.family.security.AccessControl;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.PermissionService;
import com.ninja.family.service.TenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TenantController {
    private final TenantService tenantService;
    private final PermissionService permissionService;

    @GetMapping("/tenant")
    public R<Tenant> tenant() {
        return R.ok(tenantService.get(VisitorContext.tenantId()));
    }

    @GetMapping("/tenant/config")
    public R<TenantConfig> config() {
        return R.ok(tenantService.config(VisitorContext.tenantId()));
    }

    @PatchMapping("/tenant")
    public R<Tenant> saveSettings(@RequestBody BizDtos.TenantSettingsReq req) {
        permissionService.require("settings");
        return R.ok(tenantService.saveSettings(VisitorContext.tenantId(), req));
    }

    @PatchMapping("/tenant/permissions")
    public R<TenantConfig> savePermissions(@RequestBody BizDtos.PermissionsReq req) {
        permissionService.require("settings");
        return R.ok(tenantService.savePermissions(VisitorContext.tenantId(), req));
    }

    @PostMapping("/tenant/titles")
    public R<TenantConfig> addTitle(@RequestBody BizDtos.TitleAddReq req) {
        permissionService.require("settings");
        return R.ok(tenantService.addTitle(VisitorContext.tenantId(), req));
    }

    @DeleteMapping("/tenant/titles/{titleId}")
    public R<TenantConfig> deleteTitle(@PathVariable String titleId) {
        permissionService.require("settings");
        return R.ok(tenantService.deleteTitle(VisitorContext.tenantId(), titleId));
    }

    @GetMapping("/tenant/subscription")
    public R<Tenant.SubscriptionView> subscription() {
        return R.ok(tenantService.get(VisitorContext.tenantId()).getSubscription());
    }

    @PostMapping("/tenant/subscription/renew")
    public R<Tenant> renew(@RequestBody BizDtos.SubscriptionReq req) {
        permissionService.require("subscription");
        return R.ok(tenantService.renew(VisitorContext.tenantId(), req));
    }

    @GetMapping("/changes")
    public R<List<ChangeRecord>> changes(@RequestParam(required = false) String type,
                                         @RequestParam(required = false) String keyword) {
        return R.ok(tenantService.changes(VisitorContext.tenantId(), type, keyword));
    }

    @GetMapping("/imports")
    public R<List<ImportRecord>> imports(@RequestParam(required = false) String type) {
        return R.ok(tenantService.imports(VisitorContext.tenantId(), type));
    }

    @GetMapping("/audit")
    public R<List<AuditRecord>> audit(@RequestParam(required = false) String role,
                                      @RequestParam(required = false) String keyword) {
        permissionService.require("audit");
        return R.ok(tenantService.audit(VisitorContext.tenantId(), role, keyword));
    }

    @GetMapping("/permissions/matrix")
    public R<List<Map<String, Object>>> permissionMatrix() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (String role : List.of(AccessControl.ROLE_ADMIN, AccessControl.ROLE_LEADER, AccessControl.ROLE_VICE,
                AccessControl.ROLE_ELDER, AccessControl.ROLE_MEMBER)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("role", role);
            m.put("pages", AccessControl.pagesOf(role));
            m.put("count", AccessControl.pagesOf(role).size());
            list.add(m);
        }
        return R.ok(list);
    }
}
