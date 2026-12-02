package com.ninja.family.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.entity.FamilyUser;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.TenantConfig;
import com.ninja.family.mapper.FamilyUserMapper;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.TenantConfigMapper;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 地区录入强制规则的唯一判定口径。
 *
 * 豁免：分发平台分发的账号（本地占位哈希 platform$ 前缀，或租户配置分发名单中的账号）。
 * 强制：其余账号必须录入完整省 / 市 / 区县三级，否则不得使用家族系统业务功能。
 */
@Service
@RequiredArgsConstructor
public class RegionGuardService {
    private final FamilyUserMapper userMapper;
    private final MemberMapper memberMapper;
    private final TenantConfigMapper configMapper;

    @Data
    @AllArgsConstructor
    public static class RegionStatus {
        /** 省/市/区三级是否齐全 */
        private boolean regionCompleted;
        /** 是否为分发平台账号（豁免强制录入） */
        private boolean distributedAccount;
        /** 是否必须强制录入地区 */
        private boolean regionRequired;
    }

    /** 按当前租户 + 账号判定地区状态；查不到账号按「未完成且需录入」处理（fail-close） */
    public RegionStatus status(String tenantId, String account) {
        FamilyUser user = findUser(account);
        boolean distributed = isDistributed(user, tenantId, account);
        Member member = findMember(tenantId, account, user == null ? null : user.getMemberId());
        boolean completed = member != null
                && StringUtils.hasText(member.getProvince())
                && StringUtils.hasText(member.getCity())
                && StringUtils.hasText(member.getDistrict());
        return new RegionStatus(completed, distributed, !distributed && !completed);
    }

    public FamilyUser findUser(String account) {
        if (!StringUtils.hasText(account)) return null;
        return userMapper.selectOne(
                Wrappers.lambdaQuery(FamilyUser.class).eq(FamilyUser::getAccount, account));
    }

    /** 优先按账号绑定的 memberId 定位，兜底按（租户, 账号）查成员表 */
    public Member findMember(String tenantId, String account, String memberId) {
        if (StringUtils.hasText(memberId)) {
            Member m = memberMapper.selectById(memberId);
            if (m != null && tenantId != null && tenantId.equals(m.getTenantId())) return m;
        }
        if (!StringUtils.hasText(tenantId) || !StringUtils.hasText(account)) return null;
        return memberMapper.selectOne(Wrappers.lambdaQuery(Member.class)
                .eq(Member::getTenantId, tenantId)
                .eq(Member::getAccount, account)
                .last("limit 1"));
    }

    /**
     * 分发账号识别必须同时看两个信号：
     * 1) platform$ 占位哈希 —— JIT 开通的平台分发账号（权威）；
     * 2) tenant_config.distributed_accounts_json —— 本地种子/历史分发账号。
     */
    private boolean isDistributed(FamilyUser user, String tenantId, String account) {
        if (user != null && user.getPasswordHash() != null && user.getPasswordHash().startsWith("platform$")) {
            return true;
        }
        if (!StringUtils.hasText(tenantId) || !StringUtils.hasText(account)) return false;
        TenantConfig cfg = configMapper.selectOne(
                Wrappers.lambdaQuery(TenantConfig.class).eq(TenantConfig::getTenantId, tenantId));
        List<String> distributed = cfg == null ? null : cfg.getDistributedAccounts();
        return distributed != null && distributed.contains(account);
    }
}
