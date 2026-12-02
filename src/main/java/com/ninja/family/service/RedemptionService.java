package com.ninja.family.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ninja.family.common.PageResult;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.Redemption;
import com.ninja.family.entity.RewardItem;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.RedemptionMapper;
import com.ninja.family.mapper.RewardItemMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RedemptionService extends ServiceImpl<RedemptionMapper, Redemption> {
    private final RewardItemMapper itemMapper;
    private final MemberMapper memberMapper;
    private final PointService pointService;
    private final IdGenerator idGen;

    public List<RewardItem> items(String tenantId, String status) {
        var qw = Wrappers.lambdaQuery(RewardItem.class).eq(RewardItem::getTenantId, tenantId);
        if (StringUtils.hasText(status) && !"all".equals(status)) qw.eq(RewardItem::getStatus, status);
        return itemMapper.selectList(qw);
    }

    @Transactional
    public RewardItem saveItem(String tenantId, String itemId, BizDtos.RewardItemReq req) {
        RewardItem item = (itemId == null || itemId.isBlank()) ? new RewardItem() : itemMapper.selectById(itemId);
        if (item == null) item = new RewardItem();
        item.setTenantId(tenantId);
        item.setName(req.getName());
        item.setDescription(req.getDescription());
        item.setCost(req.getCost());
        item.setStock(req.getStock());
        item.setLimitCount(req.getLimitCount());
        item.setStatus(req.getStatus() == null ? "on" : req.getStatus());
        item.setGlyph(req.getGlyph() == null ? "新" : req.getGlyph());
        item.setG1(req.getG1());
        item.setG2(req.getG2());
        if (item.getId() == null) { item.setId(idGen.next("I")); itemMapper.insert(item); }
        else itemMapper.updateById(item);
        return item;
    }

    @Transactional
    public boolean toggleItemStatus(String tenantId, String itemId, String status) {
        RewardItem item = itemMapper.selectById(itemId);
        if (item == null || !tenantId.equals(item.getTenantId())) return false;
        item.setStatus(status);
        itemMapper.updateById(item);
        return true;
    }

    @Transactional
    public boolean deleteItem(String tenantId, String itemId) {
        RewardItem item = itemMapper.selectById(itemId);
        if (item == null || !tenantId.equals(item.getTenantId())) return false;
        itemMapper.deleteById(itemId);
        return true;
    }

    /** 成员提交兑换申请，带库存与积分校验 */
    @Transactional
    public BizDtos.Result submit(String tenantId, String loginMemberId, BizDtos.RedeemReq req) {
        // 兑换只能以登录人身份提交，避免前端伪造 memberId 替他人兑换
        if (!StringUtils.hasText(loginMemberId)) return BizDtos.Result.of(false, "成员身份未登记，无法兑换");
        if (StringUtils.hasText(req.getMemberId()) && !loginMemberId.equals(req.getMemberId())) {
            return BizDtos.Result.of(false, "只能以本人身份兑换");
        }
        RewardItem item = itemMapper.selectById(req.getItemId());
        if (item == null || !tenantId.equals(item.getTenantId())) return BizDtos.Result.of(false, "兑换商品不存在");
        if (!"on".equals(item.getStatus()) || item.getStock() == null || item.getStock() <= 0) {
            return BizDtos.Result.of(false, "商品已下架或库存不足");
        }
        Member m = memberMapper.selectById(loginMemberId);
        if (m == null || !tenantId.equals(m.getTenantId())) return BizDtos.Result.of(false, "成员身份未登记");
        if (m.getPoints() == null || m.getPoints() < item.getCost()) return BizDtos.Result.of(false, "可用积分不足");

        // 提交即扣除：积分立即从可用积分扣减，审批/发放阶段不再产生冻结积分；驳回时直接返还
        if (!pointService.deductForRedemption(tenantId, loginMemberId, item.getCost(),
                "兑换扣减：" + item.getName() + "（审批通过后直接发放，驳回自动返还）", loginMemberId)) {
            return BizDtos.Result.of(false, "可用积分不足，无法兑换");
        }

        // 申请时间与时间线首节点必须取同一时刻，否则页面会出现两个相差一分钟的「申请时间」
        LocalDateTime appliedAt = LocalDateTime.now();
        String now = appliedAt.toString().substring(0, 16).replace('T', ' ');
        Redemption order = new Redemption();
        order.setId(idGen.next("R", 4));
        order.setTenantId(tenantId);
        order.setMemberId(loginMemberId);
        order.setItemId(item.getId());
        order.setItemName(item.getName());
        order.setCost(item.getCost());
        order.setStatus("pending");
        order.setApplied(appliedAt);
        order.setContact(req.getContact());
        order.setNote(req.getNote());
        order.setReviewer("");
        Redemption.TimelineEntry entry = new Redemption.TimelineEntry();
        entry.setT(now); entry.setWho(m.getNameDisplay()); entry.setText("提交兑换申请，扣除 " + item.getCost() + " 积分");
        order.setTimeline(new ArrayList<>(List.of(entry)));
        baseMapper.insert(order);
        return BizDtos.Result.of(true, "兑换申请已提交，" + item.getCost() + " 积分已扣除，等待审核");
    }

    public PageResult<Redemption> page(String tenantId, String memberId, String status, String keyword, int page, int size) {
        var qw = Wrappers.lambdaQuery(Redemption.class).eq(Redemption::getTenantId, tenantId);
        if (StringUtils.hasText(memberId)) qw.eq(Redemption::getMemberId, memberId);
        if (StringUtils.hasText(status) && !"all".equals(status)) qw.eq(Redemption::getStatus, status);
        if (StringUtils.hasText(keyword)) qw.and(w -> w.like(Redemption::getItemName, keyword).or().like(Redemption::getId, keyword));
        qw.orderByDesc(Redemption::getApplied);
        IPage<Redemption> p = baseMapper.selectPage(new Page<>(page, size), qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    /** 审核状态机：提交时已扣积分；pending->approved(待发放)/rejected(返还积分)；approved->fulfilled(仅发放商品) */
    @Transactional
    public BizDtos.Result review(String tenantId, String id, String action, String operator, String reviewNote) {
        Redemption order = baseMapper.selectById(id);
        if (order == null || !tenantId.equals(order.getTenantId())) return BizDtos.Result.of(false, "兑换单不存在");
        String now = LocalDateTime.now().toString().substring(0, 16).replace('T', ' ');
        if (order.getTimeline() == null) order.setTimeline(new ArrayList<>());
        String note = StringUtils.hasText(reviewNote) ? reviewNote.trim() : "";

        if ("approve".equals(action)) {
            if (!"pending".equals(order.getStatus())) return BizDtos.Result.of(false, "仅待审核订单可通过");
            // 积分已在提交时扣除，此处只推进状态，不再改动积分
            order.setStatus("approved");
            order.setReviewer(operator);
            addTimeline(order, now, "审核通过，待发放商品（积分已于申请时扣除）", operator);
        } else if ("reject".equals(action)) {
            if (!"pending".equals(order.getStatus())) return BizDtos.Result.of(false, "仅待审核订单可驳回");
            if (!StringUtils.hasText(note)) return BizDtos.Result.of(false, "请填写驳回原因");
            if (!pointService.refundForRedemption(tenantId, order.getMemberId(), order.getCost(),
                    "兑换驳回返还：" + order.getItemName() + "（" + note + "）", operator)) {
                return BizDtos.Result.of(false, "积分返还失败，请联系管理员");
            }
            order.setStatus("rejected");
            order.setReviewer(operator);
            order.setReviewNote(note);
            addTimeline(order, now, "申请已驳回，" + order.getCost() + " 积分已返还。原因：" + note, operator);
        } else if ("fulfill".equals(action)) {
            if (!"approved".equals(order.getStatus())) return BizDtos.Result.of(false, "仅已通过订单可发放");
            order.setStatus("fulfilled");
            addTimeline(order, now, "已发放商品（积分已于申请时扣除）", operator);
            RewardItem item = itemMapper.selectById(order.getItemId());
            if (item != null && item.getStock() != null) {
                item.setStock(item.getStock() - 1);
                itemMapper.updateById(item);
            }
        } else {
            return BizDtos.Result.of(false, "未知审核动作");
        }
        baseMapper.updateById(order);
        return BizDtos.Result.of(true, "兑换单 " + id + " 已处理");
    }

    private void addTimeline(Redemption order, String t, String text, String who) {
        Redemption.TimelineEntry e = new Redemption.TimelineEntry();
        e.setT(t); e.setText(text); e.setWho(who);
        order.getTimeline().add(e);
    }
}
