package com.ninja.family.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.common.BusinessException;
import com.ninja.family.dto.AuthDtos;
import com.ninja.family.entity.FamilyUser;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.Tenant;
import com.ninja.family.mapper.FamilyUserMapper;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.TenantMapper;
import com.ninja.family.security.AccessControl;
import com.ninja.family.security.JwtUtil;
import com.ninja.family.security.SubscriptionGuard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    private final FamilyUserMapper userMapper;
    private final MemberMapper memberMapper;
    private final TenantMapper tenantMapper;
    private final PasswordHasher hasher;
    private final JwtUtil jwtUtil;
    private final SubscriptionGuard subscriptionGuard;
    private final PlatformAccountService platformAccountService;
    private final RegionGuardService regionGuard;

    @Transactional
    public AuthDtos.LoginVO login(AuthDtos.LoginReq req) {
        FamilyUser u = userMapper.selectOne(
                Wrappers.lambdaQuery(FamilyUser.class).eq(FamilyUser::getAccount, req.getAccount()));

        // 1) 本地账号（种子/已开通）：本地密码校验
        boolean platformAuth = false;
        PlatformAccountService.PlatformAdmin platformAdmin = null;
        if (u == null || !isLocalPassword(u.getPasswordHash())) {
            // 2) 本地查不到 或 该账号是平台分发的 → 回落服务平台权威校验
            platformAdmin = platformAccountService.verify(req.getAccount(), req.getPassword());
            if (platformAdmin == null) {
                throw new BusinessException(401, 400, "账号或密码错误，或账号已停用");
            }
            if (platformAdmin.isExpired()) {
                throw BusinessException.subscriptionExpired();
            }
            // 平台校验通过：自动开通/同步本地账号与租户快照
            u = provisionFromPlatform(platformAdmin, req.getPassword());
            platformAuth = true;
        } else {
            if (!"active".equals(u.getStatus()) || !hasher.matches(req.getPassword(), u.getPasswordHash())) {
                throw new BusinessException(401, 400, "账号或密码错误，或账号已停用");
            }
        }

        // 3) 套餐到期在登录时即拦截（本地快照，平台已在上面实时复核）
        subscriptionGuard.assertActive(u.getTenantId());

        Tenant tenant = tenantMapper.selectById(u.getTenantId());
        // 家族所在地（飞线终点）：任意账号登录时按平台真值补齐本地快照。
        // 不能只在分发账号 JIT 开通时同步——族长/成员用本地密码登录 equally 需要这个值。
        if (tenant != null && !StringUtils.hasText(tenant.getRegistrationRegion())) {
            String location = platformAccountService.lookupLocation(u.getTenantId());
            if (StringUtils.hasText(location)) {
                tenant.setRegistrationRegion(location);
                tenantMapper.updateById(tenant);
            }
        }
        u.setLastLogin(LocalDateTime.now());
        userMapper.updateById(u);

        String identity = resolveIdentity(u);
        String familyName = resolveFamilyName(u, tenant);
        Map<String, Object> extra = new HashMap<>();
        extra.put("memberId", u.getMemberId());
        extra.put("identity", identity);
        extra.put("familyName", familyName);
        String token = jwtUtil.generate(u.getAccount(), u.getName(), u.getRole(), u.getTenantId(), extra);

        AuthDtos.LoginVO vo = new AuthDtos.LoginVO();
        vo.setToken(token);
        vo.setAccount(u.getAccount());
        vo.setName(u.getName());
        vo.setFamilyName(familyName);
        vo.setRole(u.getRole());
        vo.setIdentity(identity);
        vo.setTenantId(u.getTenantId());
        vo.setMemberId(u.getMemberId());
        Member meMember = u.getMemberId() == null ? null : memberMapper.selectById(u.getMemberId());
        vo.setAvatar(meMember == null ? null : meMember.getAvatar());
        vo.setHomePath(AccessControl.homePath(u.getRole()));
        if (tenant != null) {
            vo.setPlan(tenant.getPlan());
            vo.setExpireAt(tenant.getExpireAt() == null ? null : tenant.getExpireAt().toString());
        }
        // 地区强制录入状态：分发账号豁免，其余账号必须补齐省/市/区
        RegionGuardService.RegionStatus region = regionGuard.status(u.getTenantId(), u.getAccount());
        vo.setRegionCompleted(region.isRegionCompleted());
        vo.setDistributedAccount(region.isDistributedAccount());
        vo.setRegionRequired(region.isRegionRequired());
        log.info("登录成功 account={} tenant={} role={} via={}", u.getAccount(), u.getTenantId(), u.getRole(),
                platformAuth ? "platform" : "local");
        return vo;
    }

    /**
     * 家族名称的唯一来源：优先租户快照名；兜底账号姓名去掉历史「管理员」后缀。
     * 平台分发账号的姓名已改为家族名，这里再做一次兼容，保证老数据也能正确展示。
     */
    public String resolveFamilyName(FamilyUser u, Tenant tenant) {
        if (tenant != null && StringUtils.hasText(tenant.getName())) return tenant.getName();
        if (u == null || !StringUtils.hasText(u.getName())) return null;
        return u.getName().replace("管理员", "").trim();
    }

    /** /auth/me 用：仅持有账号时解析家族名称 */
    public String resolveFamilyName(FamilyUser u) {
        if (u == null) return null;
        Tenant tenant = tenantMapper.selectById(u.getTenantId());
        return resolveFamilyName(u, tenant);
    }

    /** 统一身份的唯一展示值：取成员档案 title（族长/豪杰等），为空则返回 null 由前端按 role 兜底 */
    public String resolveIdentity(FamilyUser u) {
        if (u == null) return null;
        Member m = null;
        if (StringUtils.hasText(u.getMemberId())) {
            m = memberMapper.selectById(u.getMemberId());
        }
        if (m == null && StringUtils.hasText(u.getAccount())) {
            m = memberMapper.selectOne(Wrappers.lambdaQuery(Member.class)
                    .eq(Member::getTenantId, u.getTenantId())
                    .eq(Member::getAccount, u.getAccount()).last("limit 1"));
        }
        return m != null && StringUtils.hasText(m.getTitle()) ? m.getTitle() : null;
    }

    /** 本地种子账号哈希前缀为 pbkdf2$；平台分发账号在开通时写入 platform$ 前缀以区分 */
    private boolean isLocalPassword(String hash) {
        return hash != null && hash.startsWith("pbkdf2$");
    }

    /**
     * 平台校验通过后，把分发账号与租户信息同步到本地（JIT 开通）。
     * 本地密码存占位串（不含真值），后续登录始终回平台校验，保证改密码实时生效。
     */
    private FamilyUser provisionFromPlatform(PlatformAccountService.PlatformAdmin pa, String rawPassword) {
        String tenantId = pa.getTenantId();

        // 租户快照：不存在则建，存在则刷新到期/状态（真值来自平台）
        Tenant tenant = tenantMapper.selectById(tenantId);
        if (tenant == null) {
            tenant = new Tenant();
            tenant.setId(tenantId);
            String initialName = pa.getName() == null ? tenantId : pa.getName().replace("管理员", "").trim();
            tenant.setName(initialName);
            // 家族编号只认平台 familyCode，缺失时用租户编号；族长不在开通时臆造，由成员档案解析
            tenant.setShortName(StringUtils.hasText(pa.getFamilyCode()) ? pa.getFamilyCode() : tenantId);
            tenant.setCap(100);
            tenant.setSeats(100);
            tenant.setPlan("旗舰版");
            tenant.setStatus("active");
            // 家族编号：分发平台新增租户时录入，作为本地短名/编号快照
            if (StringUtils.hasText(pa.getFamilyCode())) {
                tenant.setShortName(pa.getFamilyCode());
            }
            // 家族头像：分发平台创建时选定/上传，作为本地初始头像
            if (StringUtils.hasText(pa.getAvatar())) {
                tenant.setAvatar(pa.getAvatar());
            }
            // 家族所在地（分发平台登记的省/市/区）：飞线终点；前端按名称匹配行政区取坐标
            if (StringUtils.hasText(pa.getLocation())) {
                tenant.setRegistrationRegion(pa.getLocation());
            }
            tenant.setExpireAt(pa.getExpireAt() == null ? LocalDate.now().plusYears(1) : pa.getExpireAt());
            tenant.setCreatedAt(LocalDateTime.now());
            tenantMapper.insert(tenant);
        } else {
            boolean dirty = false;
            if (pa.getExpireAt() != null && !pa.getExpireAt().equals(tenant.getExpireAt())) {
                tenant.setExpireAt(pa.getExpireAt()); dirty = true;
            }
            String ts = pa.getTenantStatus();
            if (ts != null && !ts.equals(tenant.getStatus())) {
                tenant.setStatus(ts); dirty = true;
            }
            // 头像/编号只在本地为空时按平台真值补齐；已由家族管理员自行上传的不覆盖
            if (!StringUtils.hasText(tenant.getAvatar()) && StringUtils.hasText(pa.getAvatar())) {
                tenant.setAvatar(pa.getAvatar()); dirty = true;
            }
            if (!StringUtils.hasText(tenant.getShortName()) && StringUtils.hasText(pa.getFamilyCode())) {
                tenant.setShortName(pa.getFamilyCode()); dirty = true;
            }
            // 登记地址只在本地为空时按平台真值补齐；避免覆盖已配置的值
            if (!StringUtils.hasText(tenant.getRegistrationRegion()) && StringUtils.hasText(pa.getLocation())) {
                tenant.setRegistrationRegion(pa.getLocation()); dirty = true;
            }
            if (dirty) tenantMapper.updateById(tenant);
        }

        // 家族名称以租户快照为准；老的分发账号名可能带「管理员」后缀，这里统一归一
        String familyName = StringUtils.hasText(tenant.getName())
                ? tenant.getName()
                : (pa.getName() == null ? tenantId : pa.getName().replace("管理员", "").trim());

        // 本地账号：不存在则建，存在则刷新状态/姓名
        FamilyUser user = userMapper.selectOne(
                Wrappers.lambdaQuery(FamilyUser.class).eq(FamilyUser::getAccount, pa.getAccount()));
        if (user == null) {
            user = new FamilyUser();
            user.setTenantId(tenantId);
            user.setAccount(pa.getAccount());
            user.setPasswordHash("platform$" + java.util.UUID.randomUUID()); // 占位，不存真值
            user.setName(familyName);
            user.setRole(AccessControl.ROLE_ADMIN); // 平台分发的是家族管理员账号
            user.setStatus("active");
            user.setCreatedAt(LocalDateTime.now());
            userMapper.insert(user);
            log.info("平台分发账号已自动开通 account={} tenant={}", pa.getAccount(), tenantId);
        } else {
            user.setStatus("active");
            user.setName(familyName);
            user.setTenantId(tenantId);
            userMapper.updateById(user);
        }
        return user;
    }

    /** 从本地账号库查当前主体（供 /auth/me 用） */
    public FamilyUser findByAccount(String account) {
        return userMapper.selectOne(
                Wrappers.lambdaQuery(FamilyUser.class).eq(FamilyUser::getAccount, account));
    }
}
