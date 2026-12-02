package com.ninja.family.controller;

import com.ninja.family.common.PageResult;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Redemption;
import com.ninja.family.entity.RewardItem;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.PermissionService;
import com.ninja.family.service.RedemptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RedemptionController {
    private final RedemptionService redemptionService;
    private final PermissionService permissionService;

    @GetMapping("/reward-items")
    public R<List<RewardItem>> items(@RequestParam(required = false) String status) {
        return R.ok(redemptionService.items(VisitorContext.tenantId(), status));
    }

    @PostMapping("/reward-items")
    public R<RewardItem> createItem(@RequestBody BizDtos.RewardItemReq req) {
        permissionService.require("rewards");
        return R.ok(redemptionService.saveItem(VisitorContext.tenantId(), null, req));
    }

    @PutMapping("/reward-items/{itemId}")
    public R<RewardItem> updateItem(@PathVariable String itemId, @RequestBody BizDtos.RewardItemReq req) {
        permissionService.require("rewards");
        return R.ok(redemptionService.saveItem(VisitorContext.tenantId(), itemId, req));
    }

    @PatchMapping("/reward-items/{itemId}/status")
    public R<Boolean> toggleItem(@PathVariable String itemId, @RequestBody BizDtos.AdminStatusReq req) {
        permissionService.require("rewards");
        return R.ok(redemptionService.toggleItemStatus(VisitorContext.tenantId(), itemId, req.getStatus()));
    }

    @DeleteMapping("/reward-items/{itemId}")
    public R<Boolean> deleteItem(@PathVariable String itemId) {
        permissionService.require("rewards");
        return R.ok(redemptionService.deleteItem(VisitorContext.tenantId(), itemId));
    }

    @GetMapping("/redemptions")
    public R<PageResult<Redemption>> page(@RequestParam(required = false) String status,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "10") int size) {
        permissionService.require("redemptions");
        return R.ok(redemptionService.page(VisitorContext.tenantId(), null, status, keyword, page, size));
    }

    @PostMapping("/redemptions/{id}/review")
    public R<BizDtos.Result> review(@PathVariable String id, @RequestBody BizDtos.ReviewReq req) {
        permissionService.require("redemptions");
        return R.ok(redemptionService.review(VisitorContext.tenantId(), id, req.getAction(), req.getOperator(), req.getReviewNote()));
    }

    @PostMapping("/redeem")
    public R<BizDtos.Result> submit(@RequestBody BizDtos.RedeemReq req) {
        permissionService.require("my-shop");
        return R.ok(redemptionService.submit(VisitorContext.tenantId(), VisitorContext.memberId(), req));
    }

    @GetMapping("/me/redemptions")
    public R<PageResult<Redemption>> myRedemptions(@RequestParam(required = false) String status,
                                                   @RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        permissionService.require("my-shop");
        return R.ok(redemptionService.page(VisitorContext.tenantId(), VisitorContext.memberId(), status, null, page, size));
    }
}
