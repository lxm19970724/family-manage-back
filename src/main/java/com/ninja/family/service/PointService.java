package com.ninja.family.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ninja.family.common.BusinessException;
import com.ninja.family.common.PageResult;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.FamilyUser;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.PointLedger;
import com.ninja.family.entity.PointRule;
import com.ninja.family.mapper.FamilyUserMapper;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.PointLedgerMapper;
import com.ninja.family.mapper.PointRuleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class PointService extends ServiceImpl<PointRuleMapper, PointRule> {
    private final PointLedgerMapper ledgerMapper;
    private final MemberMapper memberMapper;
    private final FamilyUserMapper familyUserMapper;
    private final PlatformAccountService platformAccountService;
    private final IdGenerator idGen;

    /** 申诉凭证只接受本站申请图片目录，不允许外链或路径穿越 */
    private static final Pattern APPLICATION_IMAGE = Pattern.compile("^/api/files/applications/[A-Za-z0-9_.-]+$");
    private static final int MAX_APPEAL_IMAGES = 3;

    public List<PointRule> rules(String tenantId) {
        return baseMapper.selectList(Wrappers.lambdaQuery(PointRule.class)
                .eq(PointRule::getTenantId, tenantId).orderByDesc(PointRule::getPriority));
    }

    @Transactional
    public boolean toggleRule(String tenantId, String ruleId, Boolean enabled) {
        PointRule r = baseMapper.selectById(ruleId);
        if (r == null || !tenantId.equals(r.getTenantId())) return false;
        r.setEnabled(enabled != null ? enabled : !Boolean.TRUE.equals(r.getEnabled()));
        baseMapper.updateById(r);
        return true;
    }

    /** 家族管理新增/编辑加减分规则；id 为空则新建，带租户隔离校验 */
    @Transactional
    public PointRule saveRule(String tenantId, BizDtos.PointRuleReq req) {
        PointRule r;
        boolean create = req.getId() == null || req.getId().isBlank();
        if (create) {
            r = new PointRule();
            r.setId(idGen.next("R", 6));
            r.setTenantId(tenantId);
        } else {
            r = baseMapper.selectById(req.getId());
            if (r == null || !tenantId.equals(r.getTenantId())) return null;
        }
        if (StringUtils.hasText(req.getName())) r.setName(req.getName().trim());
        r.setDescription(req.getDescription());
        if (StringUtils.hasText(req.getType())) r.setType(req.getType().trim());
        r.setCond(req.getCond());
        r.setFormula(req.getFormula());
        r.setPoints(req.getPoints());
        r.setCap(req.getCap());
        r.setPriority(req.getPriority());
        r.setEnabled(req.getEnabled() == null || req.getEnabled());
        r.setThreshold(req.getThreshold());
        r.setTiers(req.getTiers());
        r.setOver(req.getOver());
        if (create) baseMapper.insert(r); else baseMapper.updateById(r);
        return r;
    }

    @Transactional
    public boolean deleteRule(String tenantId, String ruleId) {
        PointRule r = baseMapper.selectById(ruleId);
        if (r == null || !tenantId.equals(r.getTenantId())) return false;
        return baseMapper.deleteById(ruleId) > 0;
    }

    public PageResult<PointLedger> ledger(String tenantId, String keyword, int page, int size) {
        return ledger(tenantId, null, keyword, page, size);
    }

    /** 成员本人流水：按 memberId 限定，成员端无需 points 权限 */
    public PageResult<PointLedger> ledger(String tenantId, String memberId, String keyword, int page, int size) {
        var qw = Wrappers.lambdaQuery(PointLedger.class).eq(PointLedger::getTenantId, tenantId);
        if (StringUtils.hasText(memberId)) qw.eq(PointLedger::getMemberId, memberId);
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(PointLedger::getReason, keyword).or().like(PointLedger::getOperator, keyword));
        }
        qw.orderByDesc(PointLedger::getTime);
        IPage<PointLedger> p = ledgerMapper.selectPage(new Page<>(page, size), qw);
        fillOperatorNames(tenantId, p.getRecords());
        fillRuleIds(p.getRecords());
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    /** 从 autoKey（AUTO-U|date|ruleId|uid / MAN|ruleId|uid）解析规则ID回填展示字段 */
    private void fillRuleIds(List<PointLedger> records) {
        if (records == null) return;
        for (PointLedger l : records) {
            String key = l.getAutoKey();
            if (!StringUtils.hasText(key)) continue;
            String[] parts = key.split("\\|");
            if (parts.length >= 2 && (parts[0].startsWith("AUTO") || "MAN".equals(parts[0]))) {
                String ruleId = parts[0].startsWith("AUTO") ? parts[2] : parts[1];
                l.setRuleId(ruleId);
            }
        }
    }

    /**
     * 流水操作人展示名：库里存的是账号/UID，这里按账号回填昵称到瞬态字段，
     * 不改动 operator 原值，避免影响搜索与审计。无匹配时保留空值由前端兜底。
     */
    private void fillOperatorNames(String tenantId, List<PointLedger> records) {
        if (records == null || records.isEmpty()) return;
        Set<String> keys = new HashSet<>();
        for (PointLedger l : records) {
            String op = l.getOperator();
            if (StringUtils.hasText(op) && !"系统".equals(op) && !"system".equalsIgnoreCase(op)
                    && !"管理端".equals(op)) keys.add(op.trim());
        }
        if (keys.isEmpty()) return;

        Map<String, String> names = new HashMap<>(platformAccountService.findNamesByAccounts(keys));
        Map<String, String> roles = new HashMap<>();
        for (FamilyUser user : familyUserMapper.selectList(Wrappers.lambdaQuery(FamilyUser.class)
                .eq(FamilyUser::getTenantId, tenantId)
                .in(FamilyUser::getAccount, keys))) {
            if (StringUtils.hasText(user.getName())) names.putIfAbsent(user.getAccount(), user.getName());
            if (StringUtils.hasText(user.getRole())) roles.putIfAbsent(user.getAccount(), roleLabel(user.getRole()));
        }
        for (Member member : memberMapper.selectList(Wrappers.lambdaQuery(Member.class)
                .eq(Member::getTenantId, tenantId)
                .and(w -> w.in(Member::getAccount, keys).or().in(Member::getId, keys)))) {
            String display = StringUtils.hasText(member.getNameDisplay())
                    ? member.getNameDisplay() : member.getName();
            if (StringUtils.hasText(display)) {
                names.putIfAbsent(member.getAccount(), display);
                names.putIfAbsent(member.getId(), display);
            }
            String role = StringUtils.hasText(member.getRole()) ? member.getRole()
                    : (StringUtils.hasText(member.getTitle()) ? member.getTitle() : null);
            if (StringUtils.hasText(role)) {
                String label = roleLabel(role.trim());
                roles.putIfAbsent(member.getAccount(), label);
                roles.putIfAbsent(member.getId(), label);
            }
        }
        for (PointLedger l : records) {
            String key = l.getOperator() == null ? null : l.getOperator().trim();
            String display = names.get(key);
            if (StringUtils.hasText(display)) l.setOperatorName(display);
            String role = roles.get(key);
            if (StringUtils.hasText(role)) l.setOperatorRole(role);
        }
    }

    /** 操作人角色统一成中文展示口径，未知值原样返回 */
    private static String roleLabel(String raw) {
        if (raw == null) return null;
        return switch (raw.trim()) {
            case "leader" -> "族长";
            case "vice" -> "副族长";
            case "elder" -> "长老";
            case "admin" -> "租户管理员";
            case "member" -> "成员";
            default -> raw.trim();
        };
    }

    @Transactional
    public int adjust(String tenantId, BizDtos.AdjustPointsReq req) {
        if (req.getAmount() == null || req.getAmount() == 0 || req.getMemberIds() == null || req.getMemberIds().isEmpty()) {
            return 0;
        }
        int count = 0;
        for (String id : req.getMemberIds()) {
            Member m = memberMapper.selectById(id);
            if (m == null || !tenantId.equals(m.getTenantId())) continue;
            m.setPoints((m.getPoints() == null ? 0 : m.getPoints()) + req.getAmount());
            memberMapper.updateById(m);
            PointLedger l = new PointLedger();
            l.setId(idGen.next("L", 4));
            l.setTenantId(tenantId);
            l.setMemberId(id);
            l.setTime(LocalDateTime.now());
            l.setAmount(req.getAmount());
            l.setType("manual");
            l.setReason(req.getReason());
            l.setOperator(req.getOperator());
            ledgerMapper.insert(l);
            count++;
        }
        return count;
    }

    /** 兑换提交内部调用：直接扣除可用积分（不产生冻结积分），同时记一笔兑换扣减流水 */
    @Transactional
    public boolean deductForRedemption(String tenantId, String memberId, int amount, String reason, String operator) {
        Member m = memberMapper.selectById(memberId);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        int points = m.getPoints() == null ? 0 : m.getPoints();
        if (points < amount) return false;
        m.setPoints(points - amount);
        memberMapper.updateById(m);
        writeRedeemLedger(tenantId, memberId, -amount, "redeem", reason, operator);
        return true;
    }

    /** 兑换驳回内部调用：直接返还可用积分，同时记一笔退回流水 */
    @Transactional
    public boolean refundForRedemption(String tenantId, String memberId, int amount, String reason, String operator) {
        Member m = memberMapper.selectById(memberId);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        m.setPoints((m.getPoints() == null ? 0 : m.getPoints()) + amount);
        memberMapper.updateById(m);
        writeRedeemLedger(tenantId, memberId, amount, "refund", reason, operator);
        return true;
    }

    /** 兑换扣减/退回流水：提交时扣减、驳回时返还，审批与发放均不再改动积分 */
    private void writeRedeemLedger(String tenantId, String memberId, int amount, String type, String reason, String operator) {
        PointLedger l = new PointLedger();
        l.setId(idGen.next("L", 4));
        l.setTenantId(tenantId);
        l.setMemberId(memberId);
        l.setTime(LocalDateTime.now());
        l.setAmount(amount);
        l.setType(type);
        l.setReason(reason);
        l.setOperator(operator);
        ledgerMapper.insert(l);
    }

    /** 管理端：手动减分流水申诉列表（默认待审） */
    public List<PointLedger> appeals(String tenantId, String status) {
        String target = StringUtils.hasText(status) ? status : "appealed";
        var qw = Wrappers.lambdaQuery(PointLedger.class).eq(PointLedger::getTenantId, tenantId);
        if ("all".equals(target)) {
            qw.isNotNull(PointLedger::getAppealedAt).orderByDesc(PointLedger::getAppealedAt);
        } else {
            qw.eq(PointLedger::getAppealStatus, target);
            if ("appealed".equals(target)) qw.orderByAsc(PointLedger::getAppealedAt);
            else qw.orderByDesc(PointLedger::getAppealedAt);
        }
        List<PointLedger> list = ledgerMapper.selectList(qw);
        fillOperatorNames(tenantId, list);
        fillMemberNames(tenantId, list);
        return list;
    }

    /** 成员端：仅本人手动减分流水可申诉，理由必填、凭证最多 3 张本站图片 */
    @Transactional
    public PointLedger appeal(String tenantId, String memberId, String ledgerId, BizDtos.LedgerAppealReq req) {
        PointLedger row = ledgerMapper.selectById(ledgerId);
        if (row == null || !tenantId.equals(row.getTenantId())) throw new BusinessException("流水记录不存在");
        if (!StringUtils.hasText(memberId) || !memberId.equals(row.getMemberId())) {
            throw new BusinessException("只能申诉本人的积分流水");
        }
        if (!"manual".equals(row.getType()) || row.getAmount() == null || row.getAmount() >= 0) {
            throw new BusinessException("仅管理员手动减分可发起申诉");
        }
        String current = row.getAppealStatus();
        if (StringUtils.hasText(current) && !"none".equals(current) && !"rejected".equals(current)) {
            throw new BusinessException("该流水当前不可申诉");
        }
        String reason = req.getReason() == null ? "" : req.getReason().trim();
        if (!StringUtils.hasText(reason)) throw new BusinessException("请填写申诉理由");
        if (reason.length() > 500) throw new BusinessException("申诉理由不能超过 500 字");
        List<String> images = req.getAttachments() == null ? new ArrayList<>() : new ArrayList<>(req.getAttachments());
        if (images.size() > MAX_APPEAL_IMAGES) throw new BusinessException("最多上传 3 张凭证图片");
        for (String url : images) {
            if (!StringUtils.hasText(url) || !APPLICATION_IMAGE.matcher(url.trim()).matches()) {
                throw new BusinessException("凭证图片地址不合法");
            }
        }
        row.setAppealReason(reason);
        row.setAppealAttachments(images.isEmpty() ? null : images);
        row.setAppealStatus("appealed");
        row.setAppealedAt(LocalDateTime.now());
        row.setAppealReviewer(null);
        row.setAppealReviewedAt(null);
        row.setAppealReviewNote(null);
        ledgerMapper.updateById(row);
        return row;
    }

    /** 管理端审核申诉：通过返还积分并写一条 appeal 流水；驳回必须填原因并维持扣分 */
    @Transactional
    public PointLedger reviewAppeal(String tenantId, String ledgerId, BizDtos.LedgerAppealReviewReq req) {
        PointLedger row = ledgerMapper.selectById(ledgerId);
        if (row == null || !tenantId.equals(row.getTenantId())) throw new BusinessException("流水记录不存在");
        if (!"appealed".equals(row.getAppealStatus())) throw new BusinessException("该申诉已处理，不可重复审核");
        String operator = StringUtils.hasText(req.getOperator()) ? req.getOperator().trim() : "系统";
        String note = req.getNote() == null ? "" : req.getNote().trim();
        if (note.length() > 500) throw new BusinessException("审核说明不能超过 500 字");

        if ("approve".equals(req.getAction())) {
            Member m = memberMapper.selectById(row.getMemberId());
            if (m == null || !tenantId.equals(m.getTenantId())) throw new BusinessException("申诉成员不存在");
            int refund = row.getAmount() == null ? 0 : -row.getAmount();
            m.setPoints((m.getPoints() == null ? 0 : m.getPoints()) + refund);
            memberMapper.updateById(m);
            PointLedger back = new PointLedger();
            back.setId(idGen.next("L", 4));
            back.setTenantId(tenantId);
            back.setMemberId(row.getMemberId());
            back.setTime(LocalDateTime.now());
            back.setAmount(refund);
            back.setType("appeal");
            back.setReason("积分调整申诉通过返还（" + row.getReason() + "）"
                    + (StringUtils.hasText(note) ? " · " + note : ""));
            back.setOperator(operator);
            back.setAppealStatus("none");
            ledgerMapper.insert(back);
            row.setAppealStatus("approved");
        } else if ("reject".equals(req.getAction())) {
            if (!StringUtils.hasText(note)) throw new BusinessException("驳回申诉需填写原因");
            row.setAppealStatus("rejected");
        } else {
            throw new BusinessException("未知审核动作");
        }
        row.setAppealReviewer(operator);
        row.setAppealReviewedAt(LocalDateTime.now());
        row.setAppealReviewNote(StringUtils.hasText(note) ? note : null);
        ledgerMapper.updateById(row);
        return row;
    }

    /** 管理端申诉列表里的申请人昵称 */
    private void fillMemberNames(String tenantId, List<PointLedger> records) {
        if (records == null || records.isEmpty()) return;
        Set<String> ids = new HashSet<>();
        for (PointLedger l : records) if (StringUtils.hasText(l.getMemberId())) ids.add(l.getMemberId());
        if (ids.isEmpty()) return;
        for (Member m : memberMapper.selectList(Wrappers.lambdaQuery(Member.class)
                .eq(Member::getTenantId, tenantId).in(Member::getId, ids))) {
            String display = StringUtils.hasText(m.getNameDisplay()) ? m.getNameDisplay() : m.getName();
            if (!StringUtils.hasText(display)) continue;
            for (PointLedger l : records) {
                if (m.getId().equals(l.getMemberId())) l.setMemberName(display);
            }
        }
    }

    @Transactional
    public PointLedger checkLedger(String tenantId, String memberId, String operator) {
        PointLedger l = new PointLedger();
        l.setId(idGen.next("L", 4));
        l.setTenantId(tenantId);
        l.setMemberId(memberId);
        l.setTime(LocalDateTime.now());
        l.setAmount(0);
        l.setType("init");
        l.setReason("积分核对（0 变动）");
        l.setOperator(operator);
        ledgerMapper.insert(l);
        return l;
    }
}
