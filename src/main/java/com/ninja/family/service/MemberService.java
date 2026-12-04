package com.ninja.family.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ninja.family.common.BusinessException;
import com.ninja.family.common.PageResult;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.*;
import com.ninja.family.mapper.*;
import com.ninja.family.security.AccessControl;
import com.ninja.family.security.TokenUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MemberService extends ServiceImpl<MemberMapper, Member> {
    private final ChangeRecordMapper changeMapper;
    private final ImportRecordMapper importMapper;
    private final AnnouncementMapper announcementMapper;
    private final TenantMapper tenantMapper;
    private final TenantConfigMapper configMapper;
    private final FamilyUserMapper userMapper;
    private final PasswordHasher hasher;
    private final IdGenerator idGen;
    private final TokenUtil tokenUtil;

    /** 管理职位人数上限（可配置，环境变量覆盖；默认副族长 2、长老 4） */
    @Value("${family.role-limit.vice:2}")
    private int viceLimit = 2;
    @Value("${family.role-limit.elder:4}")
    private int elderLimit = 4;

    public PageResult<Member> page(String tenantId, String q, String role, String status,
                                   boolean pointsDesc, int page, int size) {
        var qw = Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId);
        if (StringUtils.hasText(q)) {
            qw.and(w -> w.like(Member::getName, q).or().like(Member::getAccount, q)
                    .or().like(Member::getTitle, q).or().like(Member::getTeam, q));
        }
        if (StringUtils.hasText(role) && !"all".equals(role)) qw.eq(Member::getRole, role);
        if (StringUtils.hasText(status) && !"all".equals(status)) qw.eq(Member::getStatus, status);
        if (pointsDesc) qw.orderByDesc(Member::getPoints);
        else qw.orderByAsc(Member::getId);
        IPage<Member> p = baseMapper.selectPage(new Page<>(page, size), qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    public Member get(String tenantId, String memberId) {
        Member m = baseMapper.selectById(memberId);
        if (m == null || !tenantId.equals(m.getTenantId())) throw BusinessException.notFound("成员不存在");
        return m;
    }

    /** 按 UID 找成员（前端多处 find(account===session.account)） */
    public Member findByAccount(String tenantId, String account) {
        return baseMapper.selectOne(Wrappers.lambdaQuery(Member.class)
                .eq(Member::getTenantId, tenantId).eq(Member::getAccount, account).last("limit 1"));
    }

    /**
     * 统一身份设置：族长/副族长/长老/豪杰/精英/新锐/成员 是同一套互斥身份。
     * 管理身份写 role（用于权限），所有身份都写 title（用于唯一展示）。
     */
    @Transactional
    public BizDtos.Result appoint(String tenantId, String memberId, String role, String operatorRole, String operator) {
        String label = StringUtils.hasText(role) ? role.trim() : AccessControl.ROLE_MEMBER;
        String targetRole = normalizeRole(label);
        if (!AccessControl.appointableRoles(operatorRole).contains(targetRole)) {
            return BizDtos.Result.of(false, "无权设置该身份");
        }
        Member m = get(tenantId, memberId);
        // 管理职位人数上限：仅当把成员「新提升」为副族长/长老时校验；本人已是该角色（重复任命）不占新名额
        if (!targetRole.equals(m.getRole())) {
            String quotaError = checkRoleQuota(tenantId, targetRole);
            if (quotaError != null) return BizDtos.Result.of(false, quotaError);
        }
        m.setRole(targetRole);
        m.setTitle(AccessControl.ROLE_MEMBER.equals(label) ? null : label);
        baseMapper.updateById(m);
        // 同步登录账号的角色与昵称：否则已登录/下次登录仍按旧 role 显示与鉴权
        syncUserRole(tenantId, m, targetRole);
        // 角色变更即时生效：提升账号令牌版本，该账号所有旧 JWT 立即失效并强制重新登录
        if (StringUtils.hasText(m.getAccount())) tokenUtil.bump(m.getAccount());
        String shown = AccessControl.ROLE_MEMBER.equals(label) ? "成员" : label;
        addChange(tenantId, m, "role", shown, "manual", operator);
        // 仅家族管理身份（族长/副族长/长老）的任免自动生成公告；豪杰/精英/族员等荣誉身份不公告
        if (AccessControl.MANAGEMENT_ROLES.contains(targetRole)) {
            autoAnnounce(tenantId, "职位变更公告",
                    displayOperator(tenantId, operator) + " 任命 " + m.getNameDisplay() + " 为" + shown + "，请留意家族身份变动");
        }
        return BizDtos.Result.of(true, m.getNameDisplay() + " 已任命为" + shown);
    }

    /** 兼容旧称号接口：与统一身份设置完全等价 */
    @Transactional
    public BizDtos.Result grantTitle(String tenantId, String memberId, String title, String operatorRole, String operator) {
        return appoint(tenantId, memberId, title, operatorRole, operator);
    }

    /**
     * 族长转让：仅当前族长（leader）可调用，把族长位置转给指定在家族成员。
     * 转让后原族长降为普通成员、接任人升为族长；双方账号角色同步，旧 token 立即失效并强制重新登录。
     * 与通用 appoint 分离：族长本就无权任命族长，转让必须走此专用链路，并在服务端二次校验操作人角色。
     */
    @Transactional
    public BizDtos.Result transferLeader(String tenantId, String targetMemberId,
                                         String operatorRole, String operatorAccount) {
        // 1. 授权：只有族长可转让
        if (!AccessControl.ROLE_LEADER.equals(operatorRole)) {
            return BizDtos.Result.of(false, "只有族长可以转让族长位置");
        }
        // 2. 原族长（操作人）必须绑定家族成员
        Member leader = StringUtils.hasText(operatorAccount)
                ? findByAccount(tenantId, operatorAccount) : null;
        if (leader == null) {
            return BizDtos.Result.of(false, "当前账号未绑定家族成员，无法转让");
        }
        // 3. 接任人校验：存在、同租户、在家族、非自己、非族长、非平台分发账号
        Member target = get(tenantId, targetMemberId);
        if (leader.getId().equals(target.getId())) {
            return BizDtos.Result.of(false, "不能转让给自己");
        }
        if (!"active".equals(target.getStatus())) {
            return BizDtos.Result.of(false, "接任人须为在家族成员");
        }
        if (AccessControl.ROLE_LEADER.equals(target.getRole())) {
            return BizDtos.Result.of(false, "接任人已是族长");
        }
        FamilyUser targetUser = userMapper.selectOne(Wrappers.lambdaQuery(FamilyUser.class)
                .eq(FamilyUser::getAccount, target.getAccount()).last("limit 1"));
        if (targetUser != null && targetUser.getPasswordHash() != null
                && targetUser.getPasswordHash().startsWith("platform$")) {
            return BizDtos.Result.of(false, "平台分发账号不能担任族长");
        }

        // 4. 角色互换（事务内）：原族长降为普通成员，接任人升为族长
        leader.setRole(AccessControl.ROLE_MEMBER);
        leader.setTitle(null);
        baseMapper.updateById(leader);
        syncUserRole(tenantId, leader, AccessControl.ROLE_MEMBER);
        tokenUtil.bump(operatorAccount);

        target.setRole(AccessControl.ROLE_LEADER);
        target.setTitle("族长");
        baseMapper.updateById(target);
        syncUserRole(tenantId, target, AccessControl.ROLE_LEADER);
        if (StringUtils.hasText(target.getAccount())) tokenUtil.bump(target.getAccount());

        // 5. 变更记录与公告
        addChange(tenantId, leader, "role", "成员", "transfer", operatorAccount);
        addChange(tenantId, target, "role", "族长", "transfer", operatorAccount);
        autoAnnounce(tenantId, "职位变更公告", leader.getNameDisplay() + " 已将族长位置转让给 "
                + target.getNameDisplay() + "，请双方重新登录以更新权限");

        return BizDtos.Result.of(true, "已将族长转让给 " + target.getNameDisplay()
                + "，您已降为普通成员，请重新登录");
    }

    /** 成员表差异导入：以 Excel 全表 UID 为准，新增开号、退出锁定、再次出现自动恢复 */
    @Transactional
    public BizDtos.Result importDiff(String tenantId, List<Object> addNames, List<String> removeIds,
                                     List<String> allUids, String operator, String fileName) {
        List<BizDtos.ImportDiffReq.MemberImportRow> adds = parseRows(addNames);
        int cap = familyThresholds(tenantId).getMemberLimit();

        List<Member> current = baseMapper.selectList(
                Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId));
        Map<String, Member> currentByUid = new HashMap<>();
        for (Member m : current) {
            if (StringUtils.hasText(m.getAccount())) currentByUid.put(m.getAccount(), m);
        }

        // 权威 UID 名单：优先 Excel 全表；老调用未传 allUids 时按 removeIds 回退
        Set<String> roster = new LinkedHashSet<>();
        if (allUids != null && !allUids.isEmpty()) {
            for (String uid : allUids) if (StringUtils.hasText(uid)) roster.add(uid.trim());
        } else {
            Set<String> removeSet = removeIds == null ? Set.of() : new HashSet<>(removeIds);
            for (Member m : current) {
                if (!removeSet.contains(m.getId()) && StringUtils.hasText(m.getAccount())) roster.add(m.getAccount());
            }
        }
        // addNames 中的 UID 也算本次名单，兼容只传新增行的调用
        for (BizDtos.ImportDiffReq.MemberImportRow row : adds) {
            if (StringUtils.hasText(row.getUid())) roster.add(row.getUid().trim());
        }

        // 按 UID 去重，重复行只取第一条
        Map<String, BizDtos.ImportDiffReq.MemberImportRow> addByUid = new LinkedHashMap<>();
        List<BizDtos.ImportDiffReq.MemberImportRow> synthetic = new ArrayList<>();
        int skipped = 0;
        for (BizDtos.ImportDiffReq.MemberImportRow row : adds) {
            String uid = row.getUid() == null ? "" : row.getUid().trim();
            if (uid.isEmpty()) { synthetic.add(row); continue; }
            if (addByUid.containsKey(uid)) { skipped++; continue; }
            addByUid.put(uid, row);
        }

        // 先算容量，失败时零副作用。退出成员不占席位，恢复成员重新占席位
        String protectedUid = operator;
        long activeCount = current.stream().filter(MemberService::isActive).count();
        long exits = current.stream().filter(m -> isActive(m) && shouldLock(m, roster, protectedUid)).count();
        long restores = current.stream().filter(m -> !isActive(m) && roster.contains(m.getAccount())).count();
        long newCount = addByUid.keySet().stream().filter(uid -> !currentByUid.containsKey(uid)).count() + synthetic.size();
        long finalActive = activeCount - exits + restores + newCount;
        if (finalActive > cap) {
            return BizDtos.Result.of(false,
                    "导入后在职成员 " + finalActive + " 人将超出 " + cap + " 人上限（新增 " + newCount
                            + " / 退出 " + exits + " / 恢复 " + restores + "），导入已拦截");
        }

        // 退出锁定 + 恢复（保留成员档案）
        int locked = 0, restored = 0;
        for (Member m : current) {
            String uid = m.getAccount();
            if (roster.contains(uid)) {
                if (!isActive(m)) {
                    applyRow(m, addByUid.get(uid));
                    m.setStatus("active");
                    m.setAccountStatus("active");
                    baseMapper.updateById(m);
                    setAccountState(tenantId, uid, true, m.getId(), m.getNameDisplay(), m.getRole());
                    addChange(tenantId, m, "join", "成员表", "import-user", operator);
                    restored++;
                }
            } else if (shouldLock(m, roster, protectedUid)) {
                m.setStatus("left");
                m.setAccountStatus("inactive");
                baseMapper.updateById(m);
                setAccountState(tenantId, uid, false, m.getId(), null, null);
                addChange(tenantId, m, "left", "成员表", "import-user", operator);
                locked++;
            }
        }

        // 新增成员并开通账号（密码=UID，仅新账号）
        long base = finalActive - newCount;
        int added = 0;
        for (Map.Entry<String, BizDtos.ImportDiffReq.MemberImportRow> e : addByUid.entrySet()) {
            String uid = e.getKey();
            if (currentByUid.containsKey(uid)) continue;
            Member m = buildImportedMember(tenantId, uid, e.getValue(), base + added + 1);
            baseMapper.insert(m);
            setAccountState(tenantId, uid, true, m.getId(), m.getNameDisplay(), m.getRole());
            addChange(tenantId, m, "join", "成员表", "import-user", operator);
            added++;
        }
        for (BizDtos.ImportDiffReq.MemberImportRow row : synthetic) {
            String uid = String.valueOf(9_0000_0000L + base + added + 1);
            Member m = buildImportedMember(tenantId, uid, row, base + added + 1);
            baseMapper.insert(m);
            setAccountState(tenantId, uid, true, m.getId(), m.getNameDisplay(), m.getRole());
            addChange(tenantId, m, "join", "成员表", "import-user", operator);
            added++;
        }

        ImportRecord rec = new ImportRecord();
        rec.setId(idGen.next("IP"));
        rec.setTenantId(tenantId);
        rec.setType("user");
        rec.setFile(StringUtils.hasText(fileName) ? fileName : "家族成员表.xlsx");
        rec.setRowCount(adds.size() + locked);
        rec.setOk(added + restored);
        rec.setWarn(skipped);
        rec.setErr(0);
        rec.setTime(LocalDateTime.now());
        rec.setStatus("success");
        importMapper.insert(rec);
        return BizDtos.Result.of(true,
                "导入完成：新增 " + added + " 人（账号/密码均为 UID） / 恢复 " + restored
                        + " 人 / 退出锁定 " + locked + " 人"
                        + (skipped > 0 ? " / 跳过重复 " + skipped + " 行" : "")
                        + "，当前在职 " + finalActive + " 人");
    }

    private static boolean isActive(Member m) {
        return m != null && !"left".equals(m.getStatus()) && !"removed".equals(m.getStatus())
                && !"inactive".equals(m.getAccountStatus());
    }

    private static boolean shouldLock(Member m, Set<String> roster, String protectedUid) {
        return isActive(m) && StringUtils.hasText(m.getAccount())
                && !roster.contains(m.getAccount())
                && !m.getAccount().equals(protectedUid);
    }

    /** 新 UID 自动开号：密码=UID（PBKDF2 存储）；已存在账号只同步状态/资料，不覆盖密码 */
    public void setAccountState(String tenantId, String uid, boolean active, String memberId,
                                String name, String role) {
        if (!StringUtils.hasText(uid)) return;
        FamilyUser u = userMapper.selectOne(
                Wrappers.lambdaQuery(FamilyUser.class).eq(FamilyUser::getAccount, uid));
        if (u == null) {
            if (!active) return;
            u = new FamilyUser();
            u.setId(UUID.randomUUID().toString());
            u.setTenantId(tenantId);
            u.setAccount(uid);
            u.setPasswordHash(hasher.hash(uid));
            u.setName(StringUtils.hasText(name) ? name : "成员 " + uid);
            u.setRole(StringUtils.hasText(role) ? role : AccessControl.ROLE_MEMBER);
            u.setMemberId(memberId);
            u.setStatus("active");
            u.setCreatedAt(LocalDateTime.now());
            userMapper.insert(u);
            return;
        }
        // 平台分发账号不由成员表/战报接管
        if (u.getPasswordHash() != null && u.getPasswordHash().startsWith("platform$")) return;
        u.setStatus(active ? "active" : "disabled");
        if (StringUtils.hasText(memberId)) u.setMemberId(memberId);
        if (StringUtils.hasText(name)) u.setName(name);
        boolean roleChanged = StringUtils.hasText(role) && !role.equals(u.getRole());
        if (roleChanged) u.setRole(role);
        userMapper.updateById(u);
        // 导入/同步导致角色变化时同样失效旧 token
        if (roleChanged) tokenUtil.bump(uid);
    }

    /** 成员身份变更后同步登录账号，保证重新登录的角色/昵称与成员档案一致 */
    private void syncUserRole(String tenantId, Member m, String role) {
        if (m == null || !StringUtils.hasText(m.getAccount())) return;
        FamilyUser u = userMapper.selectOne(Wrappers.lambdaQuery(FamilyUser.class)
                .eq(FamilyUser::getMemberId, m.getId()));
        if (u == null) {
            u = userMapper.selectOne(Wrappers.lambdaQuery(FamilyUser.class)
                    .eq(FamilyUser::getTenantId, tenantId).eq(FamilyUser::getAccount, m.getAccount()).last("limit 1"));
        }
        // 平台分发账号不属于成员表管辖，禁止被成员任命覆盖
        if (u == null || (u.getPasswordHash() != null && u.getPasswordHash().startsWith("platform$"))) return;
        u.setRole(StringUtils.hasText(role) ? role : AccessControl.ROLE_MEMBER);
        if (StringUtils.hasText(m.getNameDisplay())) u.setName(m.getNameDisplay());
        userMapper.updateById(u);
    }

    private Member buildImportedMember(String tenantId, String uid,
                                       BizDtos.ImportDiffReq.MemberImportRow row, long seq) {
        Member m = new Member();
        m.setId(idGen.next("M"));
        m.setTenantId(tenantId);
        applyRow(m, row);
        m.setAccount(uid);
        m.setPoints(0);
        m.setFrozen(0);
        m.setStatus("active");
        m.setAccountStatus("active");
        m.setChallengeCount(0);
        m.setSource(Map.of("account", "excel", "name", "excel", "role", "excel"));
        return m;
    }

    private void applyRow(Member m, BizDtos.ImportDiffReq.MemberImportRow row) {
        if (row == null) return;
        String name = StringUtils.hasText(row.getName()) ? row.getName().trim()
                : (StringUtils.hasText(row.getNameDisplay()) ? row.getNameDisplay().trim() : "未命名成员");
        m.setName(name);
        m.setNameDisplay(StringUtils.hasText(row.getNameDisplay()) ? row.getNameDisplay().trim() : name);
        m.setRole(normalizeRole(row.getRole()));
        m.setJob(StringUtils.hasText(row.getJob()) ? row.getJob().trim() : null);
        m.setLevel(row.getLevel());
        m.setTitle(StringUtils.hasText(row.getTitle()) ? row.getTitle().trim() : "新锐");
        m.setJoinDate(parseDate(row.getJoin()));
        m.setTeam(StringUtils.hasText(row.getTeam()) ? row.getTeam().trim() : null);
        m.setCaptain(false);
        m.setProvince(row.getProvince());
        m.setCity(row.getCity());
        m.setDistrict(row.getDistrict());
    }

    /** 兼容 List<String>（纯名字）与 List<Map>（Excel 完整字段）两种入参 */
    private List<BizDtos.ImportDiffReq.MemberImportRow> parseRows(List<Object> raw) {
        List<BizDtos.ImportDiffReq.MemberImportRow> out = new ArrayList<>();
        if (raw == null) return out;
        com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
        for (Object item : raw) {
            if (item == null) continue;
            if (item instanceof String s) {
                BizDtos.ImportDiffReq.MemberImportRow r = new BizDtos.ImportDiffReq.MemberImportRow();
                r.setName(s);
                out.add(r);
            } else {
                try {
                    out.add(om.convertValue(item, BizDtos.ImportDiffReq.MemberImportRow.class));
                } catch (Exception e) {
                    BizDtos.ImportDiffReq.MemberImportRow r = new BizDtos.ImportDiffReq.MemberImportRow();
                    r.setName(String.valueOf(item));
                    out.add(r);
                }
            }
        }
        return out;
    }

    private String normalizeRole(String role) {
        if (!StringUtils.hasText(role)) return AccessControl.ROLE_MEMBER;
        return switch (role.trim().toLowerCase()) {
            case "族长", "leader" -> AccessControl.ROLE_LEADER;
            case "副族长", "vice" -> AccessControl.ROLE_VICE;
            case "长老", "elder" -> AccessControl.ROLE_ELDER;
            case "成员", "member" -> AccessControl.ROLE_MEMBER;
            default -> AccessControl.ROLE_MEMBER;
        };
    }

    private LocalDate parseDate(String s) {
        if (!StringUtils.hasText(s)) return LocalDate.now();
        try {
            return LocalDate.parse(s.trim().substring(0, Math.min(10, s.trim().length())));
        } catch (Exception e) {
            return LocalDate.now();
        }
    }

    @Transactional
    public int createMissingFromReport(String tenantId, List<AbyssReport.AbyssRow> rows) {
        int created = 0;
        for (AbyssReport.AbyssRow row : rows) {
            if (row == null || row.getUid() == null || row.getUid().isBlank()) continue;
            if (findByAccount(tenantId, row.getUid()) != null) continue;
            Member m = new Member();
            m.setId(idGen.next("M"));
            m.setTenantId(tenantId);
            m.setAccount(row.getUid());
            m.setName(row.getName());
            m.setNameDisplay(row.getNameDisplay());
            m.setRole(AccessControl.ROLE_MEMBER);
            m.setTitle("新锐");
            m.setPoints(0);
            m.setFrozen(0);
            m.setStatus("active");
            m.setAccountStatus("active");
            m.setJoinDate(LocalDate.now());
            m.setChallengeCount(row.getChallenges() == null ? 0 : row.getChallenges());
            m.setSource(Map.of("account", "excel", "name", "excel", "join", "synthetic"));
            baseMapper.insert(m);
            setAccountState(tenantId, row.getUid(), true, m.getId(), m.getNameDisplay(), m.getRole());
            addChange(tenantId, m, "join", "深渊战绩表", "import-abyss", "系统");
            created++;
        }
        return created;
    }

    /**
     * 管理职位人数上限校验。只统计「在家族」成员（status=active），退出/清退不占名额。
     * 返回 null 表示允许；否则返回拒绝原因。上限为 0 表示不限制。
     */
    /** 家族统一阈值：未配置时沿用环境变量默认值，保持旧行为。 */
    private TenantConfig.Thresholds familyThresholds(String tenantId) {
        TenantConfig c = configMapper.selectById(tenantId);
        if (c != null && c.getThresholds() != null) return c.getThresholds().filled();
        TenantConfig.Thresholds fallback = new TenantConfig.Thresholds();
        fallback.setViceLimit(viceLimit);
        fallback.setElderLimit(elderLimit);
        Tenant tenant = tenantMapper.selectById(tenantId);
        if (tenant != null && tenant.getCap() != null) fallback.setMemberLimit(tenant.getCap());
        return fallback;
    }

    private String checkRoleQuota(String tenantId, String targetRole) {
        int limit;
        String name;
        TenantConfig.Thresholds th = familyThresholds(tenantId);
        if (AccessControl.ROLE_VICE.equals(targetRole)) {
            limit = th.getViceLimit();
            name = "副族长";
        } else if (AccessControl.ROLE_ELDER.equals(targetRole)) {
            limit = th.getElderLimit();
            name = "长老";
        } else {
            return null;
        }
        if (limit <= 0) return null;
        long current = countActiveRole(tenantId, targetRole);
        if (current >= limit) {
            return name + "最多可任命 " + limit + " 人，当前已有 " + current + " 人，请先调整后再任命";
        }
        return null;
    }

    /** 统计某角色在家族（active）成员数 */
    private long countActiveRole(String tenantId, String role) {
        return baseMapper.selectCount(Wrappers.lambdaQuery(Member.class)
                .eq(Member::getTenantId, tenantId)
                .eq(Member::getRole, role)
                .eq(Member::getStatus, "active"));
    }

    /** 名额使用情况：供前端展示与禁用已达上限的身份选项 */
    public Map<String, Object> roleLimitStatus(String tenantId) {
        Map<String, Object> status = new LinkedHashMap<>();
        TenantConfig.Thresholds th = familyThresholds(tenantId);
        status.put("vice", quota(tenantId, AccessControl.ROLE_VICE, th.getViceLimit(), "副族长"));
        status.put("elder", quota(tenantId, AccessControl.ROLE_ELDER, th.getElderLimit(), "长老"));
        return status;
    }

    private Map<String, Object> quota(String tenantId, String role, int limit, String name) {
        Map<String, Object> q = new LinkedHashMap<>();
        long current = countActiveRole(tenantId, role);
        q.put("role", role);
        q.put("name", name);
        q.put("current", current);
        q.put("limit", limit);
        q.put("full", limit > 0 && current >= limit);
        return q;
    }

    private void addChange(String tenantId, Member m, String type, String desc, String source, String operator) {
        ChangeRecord c = new ChangeRecord();
        c.setId(idGen.next("C"));
        c.setTenantId(tenantId);
        c.setTime(LocalDateTime.now());
        c.setMemberId(m.getId());
        c.setName(m.getNameDisplay());
        c.setType(type);
        c.setDescription(desc);
        c.setSource(source);
        c.setOperator(operator);
        changeMapper.insert(c);
    }

    /** 操作人展示名：成员昵称优先，其次登录账号姓名，最后回退账号本身 */
    private String displayOperator(String tenantId, String operator) {
        if (!StringUtils.hasText(operator)) return "系统";
        Member operatorMember = findByAccount(tenantId, operator);
        if (operatorMember != null && StringUtils.hasText(operatorMember.getNameDisplay())) {
            return operatorMember.getNameDisplay();
        }
        FamilyUser user = userMapper.selectOne(Wrappers.lambdaQuery(FamilyUser.class)
                .eq(FamilyUser::getAccount, operator).last("limit 1"));
        if (user != null && StringUtils.hasText(user.getName())) return user.getName();
        return operator;
    }

    private void autoAnnounce(String tenantId, String title, String content) {
        Announcement a = new Announcement();
        a.setId(idGen.next("A"));
        a.setTenantId(tenantId);
        a.setKind("通知");
        a.setTitle(title);
        a.setContent(content);
        a.setPinned(false);
        a.setStatus("published");
        a.setPublishedAt(LocalDateTime.now());
        a.setPublisher("系统");
        a.setAuto(true);
        a.setTag("重大变更");
        announcementMapper.insert(a);
    }
}
