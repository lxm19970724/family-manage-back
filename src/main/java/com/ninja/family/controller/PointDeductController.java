package com.ninja.family.controller;

import com.ninja.family.common.PageResult;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.PointDeductItem;
import com.ninja.family.entity.PointDeduction;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.PermissionService;
import com.ninja.family.service.PointDeductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 减分项配置 + 管理员扣分 + 成员申诉 + 管理端审批申诉。 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PointDeductController {
    private final PointDeductService pointDeductService;
    private final PermissionService permissionService;

    // ---- 减分项配置（积分规则页，需 rules 权限） ----

    @GetMapping("/point-deduct-items")
    public R<List<PointDeductItem>> items(@RequestParam(defaultValue = "false") boolean enabledOnly) {
        permissionService.require("rules");
        return R.ok(pointDeductService.items(VisitorContext.tenantId(), enabledOnly));
    }

    @PostMapping("/point-deduct-items")
    public R<PointDeductItem> createItem(@RequestBody BizDtos.PointDeductItemReq req) {
        permissionService.require("rules");
        return R.ok(pointDeductService.saveItem(VisitorContext.tenantId(), null, req));
    }

    @PutMapping("/point-deduct-items/{itemId}")
    public R<PointDeductItem> updateItem(@PathVariable String itemId, @RequestBody BizDtos.PointDeductItemReq req) {
        permissionService.require("rules");
        return R.ok(pointDeductService.saveItem(VisitorContext.tenantId(), itemId, req));
    }

    @DeleteMapping("/point-deduct-items/{itemId}")
    public R<Boolean> deleteItem(@PathVariable String itemId) {
        permissionService.require("rules");
        return R.ok(pointDeductService.deleteItem(VisitorContext.tenantId(), itemId));
    }

    // ---- 管理员扣分登记 / 申诉审批（积分管理页，需 points 权限） ----

    @PostMapping("/point-deductions")
    public R<PointDeduction> deduct(@RequestBody BizDtos.PointDeductReq req) {
        permissionService.require("points");
        return R.ok(pointDeductService.deduct(VisitorContext.tenantId(), req));
    }

    @GetMapping("/point-deductions")
    public R<PageResult<PointDeduction>> deductions(@RequestParam(required = false) String status,
                                                    @RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size) {
        permissionService.require("points");
        return R.ok(pointDeductService.page(VisitorContext.tenantId(), null, status, page, size));
    }

    @PostMapping("/point-deductions/{id}/review")
    public R<PointDeduction> review(@PathVariable String id, @RequestBody BizDtos.PointAppealReviewReq req) {
        permissionService.require("points");
        return R.ok(pointDeductService.reviewAppeal(VisitorContext.tenantId(), id, req));
    }

    // ---- 成员端：查看本人扣分记录 / 提交申诉（登录即可） ----

    @GetMapping("/me/point-deductions")
    public R<PageResult<PointDeduction>> myDeductions(@RequestParam(required = false) String status,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "50") int size) {
        return R.ok(pointDeductService.page(VisitorContext.tenantId(), VisitorContext.memberId(), status, page, size));
    }

    @PostMapping("/me/point-deductions/{id}/appeal")
    public R<PointDeduction> appeal(@PathVariable String id, @RequestBody BizDtos.PointAppealReq req) {
        return R.ok(pointDeductService.appeal(VisitorContext.tenantId(), VisitorContext.memberId(), id, req));
    }
}
