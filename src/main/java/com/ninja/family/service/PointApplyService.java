package com.ninja.family.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ninja.family.common.BusinessException;
import com.ninja.family.common.PageResult;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.PointApplyItem;
import com.ninja.family.entity.PointApplication;
import com.ninja.family.entity.PointLedger;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.PointApplyItemMapper;
import com.ninja.family.mapper.PointApplicationMapper;
import com.ninja.family.mapper.PointLedgerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/** 加分项配置 + 成员申请加分 + 管理端审批。审批通过才实际加分并写流水。 */
@Service
@RequiredArgsConstructor
public class PointApplyService extends ServiceImpl<PointApplicationMapper, PointApplication> {
    /** 附件只接受本站申请图片目录，不允许外链或路径穿越 */
    private static final Pattern APPLICATION_IMAGE = Pattern.compile("^/api/files/applications/[A-Za-z0-9_.-]+$");
    private static final int MAX_IMAGES = 3;

    private final PointApplyItemMapper itemMapper;
    private final MemberMapper memberMapper;
    private final PointLedgerMapper ledgerMapper;
    private final IdGenerator idGen;

    // ---------- 加分项配置（管理端） ----------

    public List<PointApplyItem> items(String tenantId, boolean onlyEnabled) {
        var qw = Wrappers.lambdaQuery(PointApplyItem.class).eq(PointApplyItem::getTenantId, tenantId);
        if (onlyEnabled) qw.eq(PointApplyItem::getStatus, "on");
        qw.orderByAsc(PointApplyItem::getSortOrder);
        return itemMapper.selectList(qw);
    }

    @Transactional
    public PointApplyItem saveItem(String tenantId, String itemId, BizDtos.PointApplyItemReq req) {
        if (!StringUtils.hasText(req.getName())) throw new BusinessException("加分项名称不能为空");
        if (req.getPoints() == null || req.getPoints() <= 0) throw new BusinessException("加分值必须为正整数");
        PointApplyItem item = (itemId == null || itemId.isBlank()) ? new PointApplyItem() : itemMapper.selectById(itemId);
        if (item == null) throw new BusinessException("加分项不存在");
        if (item.getId() != null && !tenantId.equals(item.getTenantId())) throw new BusinessException("加分项不属于当前家族");
        item.setTenantId(tenantId);
        item.setName(req.getName().trim());
        item.setDescription(req.getDescription());
        item.setPoints(req.getPoints());
        item.setStatus(req.getStatus() == null ? "on" : req.getStatus());
        item.setSortOrder(req.getSortOrder() == null ? 0 : req.getSortOrder());
        if (item.getId() == null) {
            item.setId(idGen.next("PAI"));
            item.setCreatedAt(LocalDateTime.now());
            itemMapper.insert(item);
        } else {
            itemMapper.updateById(item);
        }
        return item;
    }

    @Transactional
    public boolean deleteItem(String tenantId, String itemId) {
        PointApplyItem item = itemMapper.selectById(itemId);
        if (item == null || !tenantId.equals(item.getTenantId())) return false;
        itemMapper.deleteById(itemId);
        return true;
    }

    // ---------- 成员申请 ----------

    @Transactional
    public PointApplication submit(String tenantId, String memberId, BizDtos.PointApplyReq req) {
        if (!StringUtils.hasText(memberId)) throw new BusinessException("成员身份未登记，无法申请");
        PointApplyItem item = itemMapper.selectById(req.getItemId());
        if (item == null || !tenantId.equals(item.getTenantId())) throw new BusinessException("加分项不存在");
        if (!"on".equals(item.getStatus())) throw new BusinessException("该加分项已停用");
        Member m = memberMapper.selectById(memberId);
        if (m == null || !tenantId.equals(m.getTenantId())) throw new BusinessException("成员身份未登记");

        PointApplication app = new PointApplication();
        app.setId(idGen.next("PA", 4));
        app.setTenantId(tenantId);
        app.setMemberId(memberId);
        app.setItemId(item.getId());
        app.setItemName(item.getName());
        // 锁定申请时的加分值，后续配置变更不影响在途申请
        app.setPoints(item.getPoints());
        app.setReason(req.getReason());
        app.setAttachments(normalizeImages(req.getAttachments()));
        app.setStatus("pending");
        app.setAppliedAt(LocalDateTime.now());
        baseMapper.insert(app);
        return app;
    }

    /** 附件白名单校验：最多 3 张、去重、仅本站申请图片路径 */
    private static List<String> normalizeImages(List<String> images) {
        if (images == null || images.isEmpty()) return List.of();
        if (images.size() > MAX_IMAGES) throw new BusinessException("最多上传 3 张图片");
        List<String> clean = images.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
        for (String url : clean) {
            if (!APPLICATION_IMAGE.matcher(url).matches()) throw new BusinessException("附件图片地址不合法");
        }
        return clean;
    }

    public PageResult<PointApplication> page(String tenantId, String memberId, String status, int page, int size) {
        var qw = Wrappers.lambdaQuery(PointApplication.class).eq(PointApplication::getTenantId, tenantId);
        if (StringUtils.hasText(memberId)) qw.eq(PointApplication::getMemberId, memberId);
        if (StringUtils.hasText(status) && !"all".equals(status)) qw.eq(PointApplication::getStatus, status);
        qw.orderByDesc(PointApplication::getAppliedAt);
        IPage<PointApplication> p = baseMapper.selectPage(new Page<>(page, size), qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    /** 审核：approve 时真正加分并记流水；reject 不加分。均为幂等保护（仅 pending 可处理）。 */
    @Transactional
    public PointApplication review(String tenantId, String id, BizDtos.PointApplyReviewReq req) {
        PointApplication app = baseMapper.selectById(id);
        if (app == null || !tenantId.equals(app.getTenantId())) throw new BusinessException("加分申请不存在");
        if (!"pending".equals(app.getStatus())) throw new BusinessException("该申请已处理，不可重复审核");
        String operator = StringUtils.hasText(req.getOperator()) ? req.getOperator() : "系统";
        if ("approve".equals(req.getAction())) {
            Member m = memberMapper.selectById(app.getMemberId());
            if (m == null || !tenantId.equals(m.getTenantId())) throw new BusinessException("申请成员不存在");
            m.setPoints((m.getPoints() == null ? 0 : m.getPoints()) + app.getPoints());
            memberMapper.updateById(m);
            PointLedger ledger = new PointLedger();
            ledger.setId(idGen.next("L", 4));
            ledger.setTenantId(tenantId);
            ledger.setMemberId(m.getId());
            ledger.setTime(LocalDateTime.now());
            ledger.setAmount(app.getPoints());
            ledger.setType("apply");
            ledger.setReason("加分申请通过（" + app.getItemName() + "）" + (StringUtils.hasText(app.getReason()) ? " · " + app.getReason() : ""));
            ledger.setOperator(operator);
            ledgerMapper.insert(ledger);
            app.setStatus("approved");
        } else if ("reject".equals(req.getAction())) {
            if (!StringUtils.hasText(req.getReviewNote())) throw new BusinessException("请填写驳回原因");
            app.setStatus("rejected");
        } else {
            throw new BusinessException("未知审核动作");
        }
        app.setReviewer(operator);
        app.setReviewedAt(LocalDateTime.now());
        if (StringUtils.hasText(req.getReviewNote())) app.setReviewNote(req.getReviewNote().trim());
        baseMapper.updateById(app);
        return app;
    }
}
