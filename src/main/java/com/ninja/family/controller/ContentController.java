package com.ninja.family.controller;

import com.ninja.family.common.PageResult;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Announcement;
import com.ninja.family.entity.Moment;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.ContentService;
import com.ninja.family.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ContentController {
    private final ContentService contentService;
    private final PermissionService permissionService;

    @GetMapping("/announcements")
    public R<PageResult<Announcement>> announcements(@RequestParam(required = false) String status,
                                                     @RequestParam(required = false) String kind,
                                                     @RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return R.ok(contentService.announcements(VisitorContext.tenantId(), status, kind, page, size));
    }

    @PostMapping("/announcements")
    public R<Announcement> publish(@RequestBody BizDtos.AnnouncementReq req) {
        permissionService.require("content");
        return R.ok(contentService.publish(VisitorContext.tenantId(), req, VisitorContext.account()));
    }

    @PatchMapping("/announcements/{id}/pin")
    public R<Boolean> pin(@PathVariable String id, @RequestBody BizDtos.PinReq req) {
        permissionService.require("content");
        return R.ok(contentService.togglePin(VisitorContext.tenantId(), id, req.getPinned()));
    }

    @GetMapping("/moments")
    public R<PageResult<Moment>> moments(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return R.ok(contentService.moments(VisitorContext.tenantId(), page, size));
    }

    @PostMapping("/moments/{id}/moderate")
    public R<Boolean> moderate(@PathVariable String id, @RequestBody BizDtos.ModerateReq req) {
        permissionService.require("content");
        return R.ok(contentService.moderate(VisitorContext.tenantId(), id, req.getApproved()));
    }

    @PostMapping("/me/moments")
    public R<Moment> publishMoment(@RequestBody BizDtos.MomentReq req) {
        return R.ok(contentService.publishMoment(VisitorContext.tenantId(), VisitorContext.current().getMemberId(), req.getText()));
    }

    @PostMapping("/me/moments/{id}/like")
    public R<Map<String, Integer>> like(@PathVariable String id) {
        return R.ok(java.util.Collections.singletonMap("likes", contentService.like(VisitorContext.tenantId(), id)));
    }

    @PostMapping("/me/moments/{id}/comments")
    public R<Boolean> comment(@PathVariable String id, @RequestBody BizDtos.CommentReq req) {
        return R.ok(contentService.comment(VisitorContext.tenantId(), id, VisitorContext.current().getName(), req.getText()));
    }
}
