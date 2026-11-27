package com.ninja.family.controller;

import com.ninja.family.common.PageResult;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.PointApplyItem;
import com.ninja.family.entity.PointApplication;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.PermissionService;
import com.ninja.family.service.PointApplyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 加分项配置 + 加分申请。管理端接口挂 points 权限，成员端接口仅操作本人申请。 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PointApplyController {
    private final PointApplyService pointApplyService;
    private final PermissionService permissionService;

    // ---- 加分项配置（家族管理，位于积分规则页，需 rules 权限） ----

    @GetMapping("/point-apply-items")
    public R<List<PointApplyItem>> items(@RequestParam(defaultValue = "false") boolean enabledOnly) {
        permissionService.require("rules");
        return R.ok(pointApplyService.items(VisitorContext.tenantId(), enabledOnly));
    }

    @PostMapping("/point-apply-items")
    public R<PointApplyItem> createItem(@RequestBody BizDtos.PointApplyItemReq req) {
        permissionService.require("rules");
        return R.ok(pointApplyService.saveItem(VisitorContext.tenantId(), null, req));
    }

    @PutMapping("/point-apply-items/{itemId}")
    public R<PointApplyItem> updateItem(@PathVariable String itemId, @RequestBody BizDtos.PointApplyItemReq req) {
        permissionService.require("rules");
        return R.ok(pointApplyService.saveItem(VisitorContext.tenantId(), itemId, req));
    }

    @DeleteMapping("/point-apply-items/{itemId}")
    public R<Boolean> deleteItem(@PathVariable String itemId) {
        permissionService.require("rules");
        return R.ok(pointApplyService.deleteItem(VisitorContext.tenantId(), itemId));
    }

    // ---- 成员申请加分（成员端，member 角色可访问 my-points） ----

    /** 成员端读取启用的加分项（无需 points 管理权限，登录即可） */
    @GetMapping("/me/point-apply-items")
    public R<List<PointApplyItem>> myItems() {
        return R.ok(pointApplyService.items(VisitorContext.tenantId(), true));
    }

    @PostMapping("/me/point-applications")
    public R<PointApplication> submit(@RequestBody BizDtos.PointApplyReq req) {
        return R.ok(pointApplyService.submit(VisitorContext.tenantId(), VisitorContext.memberId(), req));
    }

    @GetMapping("/me/point-applications")
    public R<PageResult<PointApplication>> myApplications(@RequestParam(required = false) String status,
                                                          @RequestParam(defaultValue = "1") int page,
                                                          @RequestParam(defaultValue = "10") int size) {
        return R.ok(pointApplyService.page(VisitorContext.tenantId(), VisitorContext.memberId(), status, page, size));
    }

    // ---- 管理端审批 ----

    @GetMapping("/point-applications")
    public R<PageResult<PointApplication>> applications(@RequestParam(required = false) String status,
                                                        @RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size) {
        permissionService.require("points");
        return R.ok(pointApplyService.page(VisitorContext.tenantId(), null, status, page, size));
    }

    @PostMapping("/point-applications/{id}/review")
    public R<PointApplication> review(@PathVariable String id, @RequestBody BizDtos.PointApplyReviewReq req) {
        permissionService.require("points");
        return R.ok(pointApplyService.review(VisitorContext.tenantId(), id, req));
    }
}
