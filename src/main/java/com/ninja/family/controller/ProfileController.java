package com.ninja.family.controller;

import com.ninja.family.common.BusinessException;
import com.ninja.family.common.R;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Member;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.security.VisitorContext;
import com.ninja.family.service.RegionGuardService;
import com.ninja.family.service.RegionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProfileController {
    private final RegionService regionService;
    private final RegionGuardService regionGuard;
    private final MemberMapper memberMapper;

    @Value("${family.upload-dir:./uploads}")
    private String uploadDir;

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final long MAX_SIZE = 2L * 1024 * 1024;
    /** 内置预设头像编号：preset:1 ~ preset:6，更多编号由前端按取模兜底 */
    private static final Pattern PRESET = Pattern.compile("^preset:[1-9]$");
    /** 上传头像路径：/api/files/avatars/<文件名>，不允许子目录/穿越 */
    private static final Pattern FILE_URL = Pattern.compile("^/api/files/avatars/[A-Za-z0-9_.-]+$");

    @GetMapping("/region/tree")
    public R<java.util.List<RegionService.RegionNode>> regionTree() {
        return R.ok(regionService.tree());
    }

    @PutMapping("/me/region")
    public R<Map<String, Object>> updateRegion(@RequestBody BizDtos.RegionReq req) {
        String tenantId = VisitorContext.tenantId();
        String account = VisitorContext.account();
        String memberId = VisitorContext.memberId();
        if (memberId == null || memberId.isBlank()) {
            // JIT 账号未绑定成员时用（租户, 账号）兜底定位，避免误判失败
            Member member = regionGuard.findMember(tenantId, account, null);
            memberId = member == null ? null : member.getId();
        }
        boolean ok = memberId != null && regionService.updateMyRegion(tenantId, memberId,
                req.getProvince(), req.getCity(), req.getDistrict(), req.getRegionCode());
        RegionGuardService.RegionStatus status = regionGuard.status(tenantId, account);
        Map<String, Object> data = new HashMap<>();
        data.put("ok", ok);
        data.put("regionCompleted", status.isRegionCompleted());
        data.put("regionRequired", status.isRegionRequired());
        data.put("message", ok ? "地区资料已保存" : (memberId == null
                ? "成员身份未登记，请联系管理员先建档" : "省 / 市 / 区县校验未通过"));
        return R.ok(data);
    }

    /** 设置当前成员头像：空值恢复默认，preset:N 选预设，或已上传的图片路径 */
    @PutMapping("/me/avatar")
    public R<Map<String, Object>> updateAvatar(@RequestBody BizDtos.AvatarReq req) {
        String raw = req == null || req.getAvatar() == null ? "" : req.getAvatar().trim();
        String avatar = normalizeAvatar(raw);
        Member member = currentMember();
        if (member == null) throw new BusinessException(4000, 400, "成员身份未登记，请联系管理员先建档");
        member.setAvatar(avatar.isEmpty() ? null : avatar);
        memberMapper.updateById(member);
        return R.ok(Map.of("ok", true, "avatar", avatar));
    }

    /** 上传成员头像：任何已登录家族用户均可修改自己的头像，不依赖 settings 权限 */
    @PostMapping("/me/avatar/upload")
    public R<Map<String, Object>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BusinessException(4000, 400, "请选择图片文件");
        if (file.getSize() > MAX_SIZE) throw new BusinessException(4000, 400, "图片不能超过 2MB");
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 ? original.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXT.contains(ext)) throw new BusinessException(4000, 400, "仅支持 jpg/png/gif/webp 图片");

        Member member = currentMember();
        if (member == null) throw new BusinessException(4000, 400, "成员身份未登记，请联系管理员先建档");
        try {
            Path dir = Paths.get(uploadDir, "avatars").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String name = "member_" + VisitorContext.tenantId() + "_" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path target = dir.resolve(name).normalize();
            if (!target.startsWith(dir)) throw new BusinessException(4000, 400, "非法文件路径");
            file.transferTo(target.toFile());
            String url = "/api/files/avatars/" + name;
            member.setAvatar(url);
            memberMapper.updateById(member);
            return R.ok(Map.of("ok", true, "avatar", url, "url", url));
        } catch (BusinessException e) {
            throw e;
        } catch (IOException e) {
            return R.fail(5000, "头像上传失败：" + e.getMessage());
        }
    }

    /** 只接受空值 / preset:N / 本站头像目录路径，避免任意外链与路径穿越 */
    private static String normalizeAvatar(String raw) {
        if (raw.isEmpty()) return "";
        if (PRESET.matcher(raw).matches() || FILE_URL.matcher(raw).matches()) return raw;
        throw new BusinessException(4000, 400, "头像值不合法");
    }

    private Member currentMember() {
        return regionGuard.findMember(VisitorContext.tenantId(), VisitorContext.account(), VisitorContext.memberId());
    }
}
