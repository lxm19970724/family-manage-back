package com.ninja.family.controller;

import com.ninja.family.common.BusinessException;
import com.ninja.family.common.PageResult;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.PointApplyItem;
import com.ninja.family.entity.PointApplication;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.PermissionService;
import com.ninja.family.service.PointApplyService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 加分项配置 + 加分申请。管理端接口挂 points 权限，成员端接口仅操作本人申请。 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PointApplyController {
    private final PointApplyService pointApplyService;
    private final PermissionService permissionService;

    @Value("${family.upload-dir:./uploads}")
    private String uploadDir;

    private static final Set<String> ALLOWED_IMAGE_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final long MAX_IMAGE_SIZE = 2L * 1024 * 1024;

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

    /** 上传加分申请凭证图片：已登录成员可用，返回可访问 URL（提交时随 attachments 一起保存） */
    @PostMapping("/me/point-applications/images")
    public R<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BusinessException(4000, 400, "请选择图片文件");
        if (file.getSize() > MAX_IMAGE_SIZE) throw new BusinessException(4000, 400, "图片不能超过 2MB");
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 ? original.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_IMAGE_EXT.contains(ext)) throw new BusinessException(4000, 400, "仅支持 jpg/png/gif/webp 图片");
        try {
            Path dir = Paths.get(uploadDir, "applications").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String name = "apply_" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path target = dir.resolve(name).normalize();
            if (!target.startsWith(dir)) throw new BusinessException(4000, 400, "非法文件路径");
            file.transferTo(target.toFile());
            return R.ok(Map.of("url", "/api/files/applications/" + name));
        } catch (BusinessException e) {
            throw e;
        } catch (IOException e) {
            return R.fail(5000, "图片上传失败：" + e.getMessage());
        }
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
