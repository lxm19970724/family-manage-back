package com.ninja.family.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ninja.family.common.BusinessException;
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
    public BizDtos.Result submit(String tenantId, BizDtos.RedeemReq req) {
        RewardItem item = itemMapper.selectById(req.getItemId());
        if (item == null || !tenantId.equals(item.getTenantId())) return BizDtos.Result.of(false, "兑换商品不存在");
        if (!"on".equals(item.getStatus()) || item.getStock() == null || item.getStock() <= 0) {
            return BizDtos.Result.of(false, "商品已下架或库存不足");
        }
        Member m = memberMapper.selectById(req.getMemberId());
        if (m == null || !tenantId.equals(m.getTenantId())) return BizDtos.Result.of(false, "成员身份未登记");
        if (m.getPoints() == null || m.getPoints() < item.getCost()) return BizDtos.Result.of(false, "可用积分不足");

        String now = LocalDateTime.now().toString().substring(0, 16).replace('T', ' ');
        Redemption order = new Redemption();
        order.setId(idGen.next("R", 4));
        order.setTenantId(tenantId);
        order.setMemberId(req.getMemberId());
        order.setItemId(item.getId());
        order.setItemName(item.getName());
        order.setCost(item.getCost());
        order.setStatus("pending");
        order.setApplied(LocalDateTime.now());
        order.setContact(req.getContact());
        order.setNote(req.getNote());
        order.setReviewer("");
        Redemption.TimelineEntry entry = new Redemption.TimelineEntry();
        entry.setT(now); entry.setWho(m.getNameDisplay()); entry.setText("提交兑换申请");
        order.setTimeline(new ArrayList<>(List.of(entry)));
        baseMapper.insert(order);
        return BizDtos.Result.of(true, "兑换申请已提交，等待审核");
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

    /** 审核状态机：pending->approved(冻结)/rejected；approved->fulfilled(扣冻结) */
    @Transactional
    public BizDtos.Result review(String tenantId, String id, String action, String operator) {
        Redemption order = baseMapper.selectById(id);
        if (order == null || !tenantId.equals(order.getTenantId())) return BizDtos.Result.of(false, "兑换单不存在");
        String now = LocalDateTime.now().toString().substring(0, 16).replace('T', ' ');
        if (order.getTimeline() == null) order.setTimeline(new ArrayList<>());

        if ("approve".equals(action)) {
            if (!"pending".equals(order.getStatus())) return BizDtos.Result.of(false, "仅待审核订单可通过");
            if (!pointService.freeze(tenantId, order.getMemberId(), order.getCost())) {
                return BizDtos.Result.of(false, "成员可用积分不足，无法冻结");
            }
            order.setStatus("approved");
            order.setReviewer(operator);
            addTimeline(order, now, "审核通过，冻结 " + order.getCost() + " 积分", operator);
        } else if ("reject".equals(action)) {
            if (!"pending".equals(order.getStatus())) return BizDtos.Result.of(false, "仅待审核订单可驳回");
            order.setStatus("rejected");
            order.setReviewer(operator);
            addTimeline(order, now, "申请已驳回，积分未变动", operator);
        } else if ("fulfill".equals(action)) {
            if (!"approved".equals(order.getStatus())) return BizDtos.Result.of(false, "仅已通过订单可发放");
            if (!pointService.releaseFrozen(tenantId, order.getMemberId(), order.getCost())) {
                return BizDtos.Result.of(false, "冻结积分不足，无法发放");
            }
            order.setStatus("fulfilled");
            addTimeline(order, now, "已发放，冻结积分扣减完成", operator);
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
