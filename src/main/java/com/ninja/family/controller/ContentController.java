package com.ninja.family.controller;

import com.ninja.family.common.BusinessException;
import com.ninja.family.common.PageResult;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Announcement;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.Moment;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.security.AccessControl;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.ContentService;
import com.ninja.family.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ContentController {
    private final ContentService contentService;
    private final PermissionService permissionService;
    private final MemberMapper memberMapper;

    @Value("${family.upload-dir:./uploads}")
    private String uploadDir;

    private static final Set<String> ALLOWED_IMAGE_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final long MAX_IMAGE_SIZE = 5L * 1024 * 1024;

    @GetMapping("/announcements")
    public R<PageResult<Announcement>> announcements(@RequestParam(required = false) String status,
                                                     @RequestParam(required = false) String kind,
                                                     @RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        // 家族管理角色看全部；普通成员只看「全家族 + 本队」公告
        String role = VisitorContext.role();
        boolean manager = AccessControl.ROLE_LEADER.equals(role) || AccessControl.ROLE_VICE.equals(role)
                || AccessControl.ROLE_ELDER.equals(role);
        String myTeamId = null;
        if (!manager) {
            Member me = VisitorContext.current() == null ? null : memberMapper.selectById(VisitorContext.current().getMemberId());
            myTeamId = me == null ? "" : me.getTeam(); // 无队伍成员只看全家族公告
        }
        return R.ok(contentService.announcements(VisitorContext.tenantId(), status, kind, page, size, myTeamId));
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
        return R.ok(contentService.moments(VisitorContext.tenantId(), page, size, VisitorContext.memberId()));
    }

    @PostMapping("/moments/{id}/moderate")
    public R<Boolean> moderate(@PathVariable String id, @RequestBody BizDtos.ModerateReq req) {
        permissionService.require("content");
        return R.ok(contentService.moderate(VisitorContext.tenantId(), id, req.getApproved()));
    }

    /** 上传动态配图：已登录成员可用，返回可访问 URL（发布动态时随 images 一起提交） */
    @PostMapping("/me/moments/images")
    public R<Map<String, String>> uploadMomentImage(@RequestParam("file") MultipartFile file) {
        if (VisitorContext.current() == null) throw new BusinessException(4010, 401, "未登录");
        if (file == null || file.isEmpty()) throw new BusinessException(4000, 400, "请选择图片文件");
        if (file.getSize() > MAX_IMAGE_SIZE) throw new BusinessException(4000, 400, "图片不能超过 5MB");
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 ? original.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_IMAGE_EXT.contains(ext)) throw new BusinessException(4000, 400, "仅支持 jpg/png/gif/webp 图片");
        try {
            Path dir = Paths.get(uploadDir, "moments").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String name = "moment_" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path target = dir.resolve(name).normalize();
            if (!target.startsWith(dir)) throw new BusinessException(4000, 400, "非法文件路径");
            file.transferTo(target.toFile());
            return R.ok(Map.of("url", "/api/files/moments/" + name));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            return R.fail(5000, "图片上传失败：" + e.getMessage());
        }
    }

    @PostMapping("/me/moments")
    public R<Moment> publishMoment(@RequestBody BizDtos.MomentReq req) {
        return R.ok(contentService.publishMoment(VisitorContext.tenantId(), VisitorContext.current().getMemberId(),
                req.getText(), req.getImages()));
    }

    /** 删除自己发布的动态：仅作者本人可删，他人动态拒绝（后端按 memberId 归属校验） */
    @DeleteMapping("/me/moments/{id}")
    public R<Boolean> deleteMoment(@PathVariable String id) {
        return R.ok(contentService.deleteMoment(VisitorContext.tenantId(), VisitorContext.current().getMemberId(), id));
    }

    /** 点赞/取消点赞：以 t_moment_like 明细判重（跨设备），昵称取自登录主体存快照 */
    @PostMapping("/me/moments/{id}/like")
    public R<Map<String, Object>> like(@PathVariable String id, @RequestParam(defaultValue = "true") boolean liked) {
        return R.ok(contentService.toggleLike(VisitorContext.tenantId(), id, liked,
                VisitorContext.memberId(), VisitorContext.current().getName()));
    }

    @PostMapping("/me/moments/{id}/comments")
    public R<Boolean> comment(@PathVariable String id, @RequestBody BizDtos.CommentReq req) {
        return R.ok(contentService.comment(VisitorContext.tenantId(), id, VisitorContext.memberId(),
                VisitorContext.current().getName(), req.getText()));
    }
}
