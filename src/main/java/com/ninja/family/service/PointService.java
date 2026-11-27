package com.ninja.family.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ninja.family.common.PageResult;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.PointLedger;
import com.ninja.family.entity.PointRule;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.PointLedgerMapper;
import com.ninja.family.mapper.PointRuleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PointService extends ServiceImpl<PointRuleMapper, PointRule> {
    private final PointLedgerMapper ledgerMapper;
    private final MemberMapper memberMapper;
    private final IdGenerator idGen;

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
        var qw = Wrappers.lambdaQuery(PointLedger.class).eq(PointLedger::getTenantId, tenantId);
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(PointLedger::getReason, keyword).or().like(PointLedger::getOperator, keyword));
        }
        qw.orderByDesc(PointLedger::getTime);
        IPage<PointLedger> p = ledgerMapper.selectPage(new Page<>(page, size), qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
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

    /** 兑换审核内部调用：可用 -> 冻结 */
    @Transactional
    public boolean freeze(String tenantId, String memberId, int amount) {
        Member m = memberMapper.selectById(memberId);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        int points = m.getPoints() == null ? 0 : m.getPoints();
        if (points < amount) return false;
        m.setPoints(points - amount);
        m.setFrozen((m.getFrozen() == null ? 0 : m.getFrozen()) + amount);
        memberMapper.updateById(m);
        return true;
    }

    /** 兑换发放内部调用：冻结 -> 扣减 */
    @Transactional
    public boolean releaseFrozen(String tenantId, String memberId, int amount) {
        Member m = memberMapper.selectById(memberId);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        int frozen = m.getFrozen() == null ? 0 : m.getFrozen();
        if (frozen < amount) return false;
        m.setFrozen(frozen - amount);
        memberMapper.updateById(m);
        return true;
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
