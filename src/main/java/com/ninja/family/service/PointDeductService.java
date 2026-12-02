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
import com.ninja.family.entity.PointDeductItem;
import com.ninja.family.entity.PointDeduction;
import com.ninja.family.entity.PointLedger;
import com.ninja.family.mapper.FamilyUserMapper;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.PointDeductItemMapper;
import com.ninja.family.mapper.PointDeductionMapper;
import com.ninja.family.mapper.PointLedgerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 减分项配置 + 管理员直接扣分 + 成员申诉 + 管理员审批申诉。
 * 扣分立即生效并写负分流水；申诉通过时返还积分并写正分流水，驳回则维持扣分。
 */
@Service
@RequiredArgsConstructor
public class PointDeductService extends ServiceImpl<PointDeductionMapper, PointDeduction> {
    private final PointDeductItemMapper itemMapper;
    private final MemberMapper memberMapper;
    private final PointLedgerMapper ledgerMapper;
    private final FamilyUserMapper familyUserMapper;
    private final PlatformAccountService platformAccountService;
    private final IdGenerator idGen;

    // ---------- 减分项配置（家族管理，需 rules 权限） ----------

    public List<PointDeductItem> items(String tenantId, boolean onlyEnabled) {
        var qw = Wrappers.lambdaQuery(PointDeductItem.class).eq(PointDeductItem::getTenantId, tenantId);
        if (onlyEnabled) qw.eq(PointDeductItem::getStatus, "on");
        qw.orderByAsc(PointDeductItem::getSortOrder);
        return itemMapper.selectList(qw);
    }

    @Transactional
    public PointDeductItem saveItem(String tenantId, String itemId, BizDtos.PointDeductItemReq req) {
        if (!StringUtils.hasText(req.getName())) throw new BusinessException("减分项名称不能为空");
        if (req.getPoints() == null || req.getPoints() <= 0) throw new BusinessException("扣分值必须为正整数");
        PointDeductItem item = (itemId == null || itemId.isBlank()) ? new PointDeductItem() : itemMapper.selectById(itemId);
        if (item == null) throw new BusinessException("减分项不存在");
        if (item.getId() != null && !tenantId.equals(item.getTenantId())) throw new BusinessException("减分项不属于当前家族");
        item.setTenantId(tenantId);
        item.setName(req.getName().trim());
        item.setDescription(req.getDescription());
        item.setPoints(req.getPoints());
        item.setStatus(req.getStatus() == null ? "on" : req.getStatus());
        item.setSortOrder(req.getSortOrder() == null ? 0 : req.getSortOrder());
        if (item.getId() == null) {
            item.setId(idGen.next("PDI"));
            item.setCreatedAt(LocalDateTime.now());
            itemMapper.insert(item);
        } else {
            itemMapper.updateById(item);
        }
        return item;
    }

    @Transactional
    public boolean deleteItem(String tenantId, String itemId) {
        PointDeductItem item = itemMapper.selectById(itemId);
        if (item == null || !tenantId.equals(item.getTenantId())) return false;
        itemMapper.deleteById(itemId);
        return true;
    }

    // ---------- 管理员扣分 ----------

    @Transactional
    public PointDeduction deduct(String tenantId, BizDtos.PointDeductReq req) {
        if (!StringUtils.hasText(req.getMemberId())) throw new BusinessException("请选择扣分成员");
        PointDeductItem item = itemMapper.selectById(req.getItemId());
        if (item == null || !tenantId.equals(item.getTenantId())) throw new BusinessException("减分项不存在");
        if (!"on".equals(item.getStatus())) throw new BusinessException("该减分项已停用");
        Member m = memberMapper.selectById(req.getMemberId());
        if (m == null || !tenantId.equals(m.getTenantId())) throw new BusinessException("扣分成员不存在");

        PointDeduction record = new PointDeduction();
        record.setId(idGen.next("PD", 4));
        record.setTenantId(tenantId);
        record.setMemberId(m.getId());
        record.setItemId(item.getId());
        record.setItemName(item.getName());
        // 锁定扣分分值，后续配置变更不影响已登记记录
        record.setPoints(item.getPoints());
        record.setReason(req.getReason());
        record.setStatus("active");
        record.setOperator(StringUtils.hasText(req.getOperator()) ? req.getOperator() : "系统");
        record.setCreatedAt(LocalDateTime.now());
        baseMapper.insert(record);

        m.setPoints((m.getPoints() == null ? 0 : m.getPoints()) - item.getPoints());
        memberMapper.updateById(m);
        PointLedger ledger = new PointLedger();
        ledger.setId(idGen.next("L", 4));
        ledger.setTenantId(tenantId);
        ledger.setMemberId(m.getId());
        ledger.setTime(LocalDateTime.now());
        ledger.setAmount(-item.getPoints());
        ledger.setType("deduct");
        ledger.setReason("扣分登记（" + item.getName() + "）" + (StringUtils.hasText(req.getReason()) ? " · " + req.getReason() : ""));
        ledger.setOperator(record.getOperator());
        ledgerMapper.insert(ledger);
        return record;
    }

    public PageResult<PointDeduction> page(String tenantId, String memberId, String status, int page, int size) {
        var qw = Wrappers.lambdaQuery(PointDeduction.class).eq(PointDeduction::getTenantId, tenantId);
        if (StringUtils.hasText(memberId)) qw.eq(PointDeduction::getMemberId, memberId);
        if (StringUtils.hasText(status) && !"all".equals(status)) qw.eq(PointDeduction::getStatus, status);
        qw.orderByDesc(PointDeduction::getCreatedAt);
        IPage<PointDeduction> p = baseMapper.selectPage(new Page<>(page, size), qw);
        fillOperatorNames(tenantId, p.getRecords());
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    /** 登记人展示名：库里存账号/UID，按账号回填昵称到瞬态字段，前端不必再查成员列表。 */
    private void fillOperatorNames(String tenantId, List<PointDeduction> records) {
        if (records == null || records.isEmpty()) return;
        Set<String> keys = new HashSet<>();
        for (PointDeduction record : records) {
            String op = record.getOperator();
            if (StringUtils.hasText(op) && !"系统".equals(op) && !"system".equalsIgnoreCase(op)
                    && !"管理端".equals(op)) keys.add(op.trim());
        }
        if (keys.isEmpty()) return;

        Map<String, String> names = new HashMap<>(platformAccountService.findNamesByAccounts(keys));
        for (FamilyUser user : familyUserMapper.selectList(Wrappers.lambdaQuery(FamilyUser.class)
                .eq(FamilyUser::getTenantId, tenantId)
                .in(FamilyUser::getAccount, keys))) {
            if (StringUtils.hasText(user.getName())) names.putIfAbsent(user.getAccount(), user.getName());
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
        }
        for (PointDeduction record : records) {
            String display = names.get(record.getOperator() == null ? null : record.getOperator().trim());
            if (StringUtils.hasText(display)) record.setOperatorName(display);
        }
    }

    // ---------- 成员申诉 ----------

    /** 仅本人、仅扣分生效或申诉驳回后可申诉；appealed/revoked 不可重复提交 */
    @Transactional
    public PointDeduction appeal(String tenantId, String memberId, String id, BizDtos.PointAppealReq req) {
        PointDeduction record = baseMapper.selectById(id);
        if (record == null || !tenantId.equals(record.getTenantId())) throw new BusinessException("扣分记录不存在");
        if (!StringUtils.hasText(memberId) || !memberId.equals(record.getMemberId())) throw new BusinessException("只能申诉本人的扣分记录");
        if (!"active".equals(record.getStatus()) && !"rejected".equals(record.getStatus())) {
            throw new BusinessException("该扣分记录当前不可申诉");
        }
        record.setStatus("appealed");
        record.setAppealReason(req.getReason());
        record.setAppealedAt(LocalDateTime.now());
        record.setReviewer(null);
        record.setReviewedAt(null);
        record.setReviewNote(null);
        baseMapper.updateById(record);
        return record;
    }

    // ---------- 管理员审批申诉 ----------

    /** approve=返还积分并写正分流水；reject=维持扣分。仅 appealed 可处理，幂等保护。 */
    @Transactional
    public PointDeduction reviewAppeal(String tenantId, String id, BizDtos.PointAppealReviewReq req) {
        PointDeduction record = baseMapper.selectById(id);
        if (record == null || !tenantId.equals(record.getTenantId())) throw new BusinessException("扣分记录不存在");
        if (!"appealed".equals(record.getStatus())) throw new BusinessException("该申诉已处理，不可重复审核");

        String operator = StringUtils.hasText(req.getOperator()) ? req.getOperator() : "系统";
        if ("approve".equals(req.getAction())) {
            Member m = memberMapper.selectById(record.getMemberId());
            if (m == null || !tenantId.equals(m.getTenantId())) throw new BusinessException("申诉成员不存在");
            m.setPoints((m.getPoints() == null ? 0 : m.getPoints()) + record.getPoints());
            memberMapper.updateById(m);
            PointLedger ledger = new PointLedger();
            ledger.setId(idGen.next("L", 4));
            ledger.setTenantId(tenantId);
            ledger.setMemberId(m.getId());
            ledger.setTime(LocalDateTime.now());
            ledger.setAmount(record.getPoints());
            ledger.setType("appeal");
            ledger.setReason("申诉通过返还（" + record.getItemName() + "）" + (StringUtils.hasText(req.getNote()) ? " · " + req.getNote() : ""));
            ledger.setOperator(operator);
            ledgerMapper.insert(ledger);
            record.setStatus("revoked");
        } else if ("reject".equals(req.getAction())) {
            record.setStatus("rejected");
        } else {
            throw new BusinessException("未知审核动作");
        }
        record.setReviewer(operator);
        record.setReviewedAt(LocalDateTime.now());
        record.setReviewNote(req.getNote());
        baseMapper.updateById(record);
        return record;
    }
}
