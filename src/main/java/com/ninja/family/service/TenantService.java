package com.ninja.family.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.common.BusinessException;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.AuditRecord;
import com.ninja.family.entity.ChangeRecord;
import com.ninja.family.entity.FamilyUser;
import com.ninja.family.entity.ImportRecord;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.PointRule;
import com.ninja.family.entity.Tenant;
import com.ninja.family.entity.TenantConfig;
import com.ninja.family.mapper.*;
import com.ninja.family.security.AccessControl;
import com.ninja.family.security.VisitorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TenantService {
    private final TenantMapper tenantMapper;
    private final TenantConfigMapper configMapper;
    private final MemberMapper memberMapper;
    private final ChangeRecordMapper changeMapper;
    private final ImportRecordMapper importMapper;
    private final AuditRecordMapper auditMapper;
    private final FamilyUserMapper userMapper;
    private final PointRuleMapper ruleMapper;
    private final PlatformAccountService platformAccountService;

    public Tenant get(String tenantId) {
        Tenant t = tenantMapper.selectById(tenantId);
        if (t == null) throw BusinessException.notFound("家族不存在");
        int used = Math.toIntExact(memberMapper.selectCount(
                Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId)));
        Tenant.SubscriptionView sv = new Tenant.SubscriptionView();
        sv.setPlan(t.getPlan());
        sv.setSeats(t.getSeats());
        sv.setUsedSeats(used);
        sv.setRemaining(t.getSeats() == null ? 0 : t.getSeats() - used);
        sv.setExpireAt(t.getExpireAt());
        sv.setStatus(t.getStatus());
        t.setSubscription(sv);
        resolveLeaderSnapshot(t, tenantId);
        resolveShortNameSnapshot(t);
        return t;
    }

    /**
     * 族长展示名不能沿用历史快照里的家族名。
     * 真值取本地登录账号中 role=leader 的成员档案；兜底再取成员表 leader。
     */
    private void resolveLeaderSnapshot(Tenant t, String tenantId) {
        List<FamilyUser> leaders = userMapper.selectList(Wrappers.lambdaQuery(FamilyUser.class)
                .eq(FamilyUser::getTenantId, tenantId)
                .eq(FamilyUser::getRole, AccessControl.ROLE_LEADER));
        for (FamilyUser u : leaders) {
            String display = resolveUserDisplayName(u);
            if (StringUtils.hasText(display)) {
                t.setLeader(display);
                return;
            }
        }
        Member leader = memberMapper.selectOne(Wrappers.lambdaQuery(Member.class)
                .eq(Member::getTenantId, tenantId)
                .eq(Member::getRole, AccessControl.ROLE_LEADER)
                .last("limit 1"));
        if (leader != null) {
            String display = StringUtils.hasText(leader.getNameDisplay())
                    ? leader.getNameDisplay() : leader.getName();
            if (StringUtils.hasText(display)) {
                t.setLeader(display);
                return;
            }
        }
        // 历史脏数据：族长被初始化成家族名时宁可留空，也不能展示错误姓名
        if (StringUtils.hasText(t.getName()) && t.getName().equals(t.getLeader())) t.setLeader("");
    }

    private String resolveUserDisplayName(FamilyUser u) {
        if (StringUtils.hasText(u.getMemberId())) {
            Member member = memberMapper.selectById(u.getMemberId());
            if (member != null) {
                if (StringUtils.hasText(member.getNameDisplay())) return member.getNameDisplay();
                if (StringUtils.hasText(member.getName())) return member.getName();
            }
        }
        if (StringUtils.hasText(u.getName())) return u.getName();
        return u.getAccount();
    }

    /** 历史快照把家族名误写成家族编号时，回退为租户编号。 */
    private void resolveShortNameSnapshot(Tenant t) {
        if (!StringUtils.hasText(t.getShortName())
                || (StringUtils.hasText(t.getName()) && t.getName().equals(t.getShortName()))) {
            t.setShortName(t.getId());
        }
    }

    public TenantConfig config(String tenantId) {
        TenantConfig c = configMapper.selectById(tenantId);
        if (c == null) {
            c = new TenantConfig();
            c.setId(tenantId);
            c.setTenantId(tenantId);
            c.setTeams(new ArrayList<>());
            c.setPointRoles(new ArrayList<>());
            c.setDistributedAccounts(new ArrayList<>());
        }
        if (c.getThresholds() == null) c.setThresholds(new TenantConfig.Thresholds());
        c.getThresholds().filled();
        return c;
    }

    @Transactional
    public Tenant saveSettings(String tenantId, BizDtos.TenantSettingsReq req) {
        Tenant t = get(tenantId);
        if (StringUtils.hasText(req.getName())) t.setName(req.getName());
        if (req.getShortName() != null) t.setShortName(req.getShortName());
        if (StringUtils.hasText(req.getLeader())) t.setLeader(req.getLeader());
        if (req.getAvatar() != null) t.setAvatar(req.getAvatar());
        tenantMapper.updateById(t);
        return t;
    }

    @Transactional
    public TenantConfig savePermissions(String tenantId, BizDtos.PermissionsReq req) {
        TenantConfig c = config(tenantId);
        c.setPointRoles(req.getPointRoles() == null ? List.of() : req.getPointRoles());
        c.setDistributedAccounts(req.getDistributedAccounts() == null ? List.of() : req.getDistributedAccounts());
        if (c.getId() == null) configMapper.insert(c); else configMapper.updateById(c);
        return c;
    }

    /**
     * 家族设置统一入口：保存阈值后同步已有积分规则，避免「设置页一套、规则页一套」口径漂移。
     * 同步范围是请假自动扣分（monthEndAbsent）、全勤加分（monthEnd）与伤害门槛（upload）三类旧版规则；
     * v2 结构化规则由用户在规则页自行维护，不在此覆盖。
     */
    @Transactional
    public TenantConfig.Thresholds saveThresholds(String tenantId, TenantConfig.Thresholds req) {
        TenantConfig.Thresholds t = req == null ? new TenantConfig.Thresholds() : copyThresholds(req);
        t.filled();

        TenantConfig c = config(tenantId);
        c.setThresholds(t);
        if (c.getId() == null) configMapper.insert(c); else configMapper.updateById(c);

        List<PointRule> rules = ruleMapper.selectList(Wrappers.lambdaQuery(PointRule.class)
                .eq(PointRule::getTenantId, tenantId).eq(PointRule::getEnabled, true));
        for (PointRule rule : rules) {
            PointRule.OverRule o = rule.getOver();
            if (o == null) continue;
            String trigger = o.getTrigger() == null ? "" : o.getTrigger().toLowerCase(Locale.ROOT);
            if ("monthEndAbsent".equals(trigger)) {
                o.setMissedTimes(t.getMonthlyLeaveLimit());
                o.setLowChallenge(t.getLowChallenge());
                o.setMissedPenalty(t.getMissedPenalty());
                ruleMapper.updateById(rule);
            } else if ("monthEnd".equals(trigger)) {
                o.setDamageFloor(t.getDamageFloor());
                o.setQualifiedFloor(t.getDamageFloor());
                o.setQualifiedTimes(t.getQualifiedTimes());
                o.setBonus(t.getQualifiedBonus());
                ruleMapper.updateById(rule);
            } else if ("upload".equals(trigger) && rule.getThreshold() != null) {
                rule.setThreshold((int) Math.min(t.getDamageFloor(), Integer.MAX_VALUE));
                ruleMapper.updateById(rule);
            }
        }

        Tenant tenant = tenantMapper.selectById(tenantId);
        if (tenant != null) {
            tenant.setCap(t.getMemberLimit());
            tenantMapper.updateById(tenant);
        }

        ChangeRecord record = new ChangeRecord();
        record.setTenantId(tenantId);
        record.setTime(LocalDateTime.now());
        record.setName("家族阈值配置");
        record.setType("settings");
        record.setDescription(describeThresholds(t));
        record.setSource("family-settings");
        record.setOperator(VisitorContext.account());
        changeMapper.insert(record);
        return t;
    }

    private TenantConfig.Thresholds copyThresholds(TenantConfig.Thresholds r) {
        TenantConfig.Thresholds t = new TenantConfig.Thresholds();
        t.setWeeklyLeaveLimit(r.getWeeklyLeaveLimit());
        t.setMonthlyLeaveLimit(r.getMonthlyLeaveLimit());
        t.setLowChallenge(r.getLowChallenge());
        t.setMixed3MinChallenges(r.getMixed3MinChallenges());
        t.setDangerExtraLeaves(r.getDangerExtraLeaves());
        t.setDamageFloor(r.getDamageFloor());
        t.setTeamSizeLimit(r.getTeamSizeLimit());
        t.setMemberLimit(r.getMemberLimit());
        t.setViceLimit(r.getViceLimit());
        t.setElderLimit(r.getElderLimit());
        t.setMissedPenalty(r.getMissedPenalty());
        t.setQualifiedTimes(r.getQualifiedTimes());
        t.setQualifiedBonus(r.getQualifiedBonus());
        return t;
    }

    private String describeThresholds(TenantConfig.Thresholds t) {
        return "每周请假≤" + t.getWeeklyLeaveLimit() + "次；月度扣分线" + t.getMonthlyLeaveLimit()
                + "次；混三<" + t.getLowChallenge() + "次；最低伤害" + t.getDamageFloor()
                + "；每队≤" + t.getTeamSizeLimit() + "人；成员≤" + t.getMemberLimit() + "人";
    }

    public List<ChangeRecord> changes(String tenantId, String type, String keyword) {
        var qw = Wrappers.lambdaQuery(ChangeRecord.class).eq(ChangeRecord::getTenantId, tenantId);
        if (StringUtils.hasText(type) && !"all".equals(type)) qw.eq(ChangeRecord::getType, type);
        if (StringUtils.hasText(keyword)) qw.and(w -> w.like(ChangeRecord::getName, keyword).or().like(ChangeRecord::getDescription, keyword));
        qw.orderByDesc(ChangeRecord::getTime);
        List<ChangeRecord> records = changeMapper.selectList(qw);
        fillOperatorDisplayNames(records);
        return records;
    }

    /** 操作人展示姓名：平台分发账号查 tenant_admin.name，本地账号查 t_family_user.name，成员账号查 nameDisplay。 */
    private void fillOperatorDisplayNames(List<ChangeRecord> records) {
        if (records == null || records.isEmpty()) return;
        Set<String> accounts = new HashSet<>();
        for (ChangeRecord record : records) {
            String op = record.getOperator();
            if (StringUtils.hasText(op) && !"系统".equals(op) && !"system".equalsIgnoreCase(op)) accounts.add(op);
        }
        if (accounts.isEmpty()) return;

        Map<String, String> names = new HashMap<>(platformAccountService.findNamesByAccounts(accounts));
        for (FamilyUser user : userMapper.selectList(Wrappers.lambdaQuery(FamilyUser.class)
                .in(FamilyUser::getAccount, accounts))) {
            if (StringUtils.hasText(user.getName())) names.putIfAbsent(user.getAccount(), user.getName());
        }
        for (Member member : memberMapper.selectList(Wrappers.lambdaQuery(Member.class)
                .in(Member::getAccount, accounts))) {
            if (StringUtils.hasText(member.getNameDisplay())) names.putIfAbsent(member.getAccount(), member.getNameDisplay());
        }
        for (ChangeRecord record : records) {
            String display = names.get(record.getOperator());
            if (StringUtils.hasText(display)) record.setOperator(display);
        }
    }

    public List<ImportRecord> imports(String tenantId, String type) {
        var qw = Wrappers.lambdaQuery(ImportRecord.class).eq(ImportRecord::getTenantId, tenantId);
        if (StringUtils.hasText(type) && !"all".equals(type)) qw.eq(ImportRecord::getType, type);
        qw.orderByDesc(ImportRecord::getTime);
        return importMapper.selectList(qw);
    }

    public List<AuditRecord> audit(String tenantId, String role, String keyword) {
        var qw = Wrappers.lambdaQuery(AuditRecord.class).eq(AuditRecord::getTenantId, tenantId);
        if (StringUtils.hasText(role) && !"all".equals(role)) qw.eq(AuditRecord::getRole, role);
        if (StringUtils.hasText(keyword)) qw.and(w -> w.like(AuditRecord::getWho, keyword).or().like(AuditRecord::getAction, keyword));
        qw.orderByDesc(AuditRecord::getTime);
        return auditMapper.selectList(qw);
    }

    /** 续费/升级：本地快照更新；生产应由服务平台权威执行后同步过来 */
    @Transactional
    public Tenant renew(String tenantId, BizDtos.SubscriptionReq req) {
        Tenant t = get(tenantId);
        String plan = req.getPlan();
        int seats = switch (plan == null ? "" : plan) {
            case "旗舰版" -> 100;
            case "标准版" -> 60;
            case "基础版" -> 30;
            default -> t.getSeats() == null ? 30 : t.getSeats();
        };
        t.setPlan(plan);
        t.setSeats(seats);
        int months = req.getMonths() == null ? 12 : req.getMonths();
        boolean byDay = "day".equalsIgnoreCase(req.getTermUnit());
        LocalDate base = t.getExpireAt() != null && t.getExpireAt().isAfter(LocalDate.now()) ? t.getExpireAt() : LocalDate.now();
        t.setExpireAt(byDay ? base.plusDays(months) : base.plusMonths(months));
        t.setStatus("active");
        tenantMapper.updateById(t);
        return t;
    }
}
