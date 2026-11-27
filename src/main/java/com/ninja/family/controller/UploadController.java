package com.ninja.family.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.common.BusinessException;
import com.ninja.family.common.R;
import com.ninja.family.entity.Tenant;
import com.ninja.family.mapper.TenantMapper;
import com.ninja.family.security.LoginUser;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 文件上传：家族头像（仅管理员可上传，写操作经 settings 权限校验） */
@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class UploadController {
    private final PermissionService permissionService;
    private final TenantMapper tenantMapper;

    @Value("${family.upload-dir:./uploads}")
    private String uploadDir;

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final long MAX_SIZE = 2L * 1024 * 1024;

    /** 上传家族头像，返回可访问 URL（/api/files/avatars/...） */
    @PostMapping("/avatar")
    public R<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        try {
            permissionService.require("settings");
            LoginUser user = VisitorContext.current();
            if (user == null) throw new BusinessException(4010, 401, "未登录");
            if (file == null || file.isEmpty()) throw new BusinessException(4000, 400, "请选择图片文件");
            if (file.getSize() > MAX_SIZE) throw new BusinessException(4000, 400, "图片不能超过 2MB");

            String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
            int dot = original.lastIndexOf('.');
            String ext = dot >= 0 ? original.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
            if (!ALLOWED_EXT.contains(ext)) throw new BusinessException(4000, 400, "仅支持 jpg/png/gif/webp 图片");

            Path dir = Paths.get(uploadDir, "avatars").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String name = user.getTenantId() + "_" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path target = dir.resolve(name).normalize();
            // 防目录穿越：目标必须仍在头像目录内
            if (!target.startsWith(dir)) throw new BusinessException(4000, 400, "非法文件路径");
            file.transferTo(target.toFile());

            String url = "/api/files/avatars/" + name;
            // 同步写入家族资料，前端无需再点一次「保存资料」
            Tenant t = tenantMapper.selectById(user.getTenantId());
            if (t != null) {
                t.setAvatar(url);
                tenantMapper.updateById(t);
            }
            return R.ok(Map.of("url", url));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            return R.fail(5000, "上传失败：" + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
    }
}
