package com.ninja.family.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ninja.family.common.PageResult;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Announcement;
import com.ninja.family.entity.Moment;
import com.ninja.family.mapper.AnnouncementMapper;
import com.ninja.family.mapper.MomentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ContentService extends ServiceImpl<AnnouncementMapper, Announcement> {
    private final MomentMapper momentMapper;
    private final IdGenerator idGen;

    /** 动态图片只接受本站 moments 目录，杜绝外链与路径穿越 */
    private static final Pattern MOMENT_IMAGE = Pattern.compile("^/api/files/moments/[A-Za-z0-9_.-]+$");
    private static final int MAX_IMAGES = 9;

    /**
     * 公告列表：全家族公告（team_id 为空）人人可见；队伍专属公告仅该队成员与管理端可见。
     * @param myTeamId 当前成员所属队伍ID；管理端传 null 表示看全部
     */
    public PageResult<Announcement> announcements(String tenantId, String status, String kind,
                                                  int page, int size, String myTeamId) {
        var qw = Wrappers.lambdaQuery(Announcement.class).eq(Announcement::getTenantId, tenantId);
        if (StringUtils.hasText(status) && !"all".equals(status)) qw.eq(Announcement::getStatus, status);
        if (StringUtils.hasText(kind) && !"all".equals(kind)) qw.eq(Announcement::getKind, kind);
        // 非管理端：只取「全家族 或 本队」公告，避免跨队信息泄露
        if (myTeamId != null) {
            qw.and(w -> w.isNull(Announcement::getTeamId)
                    .or().eq(Announcement::getTeamId, myTeamId));
        }
        qw.orderByDesc(Announcement::getPinned).orderByDesc(Announcement::getPublishedAt);
        IPage<Announcement> p = baseMapper.selectPage(new Page<>(page, size), qw);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    @Transactional
    public Announcement publish(String tenantId, BizDtos.AnnouncementReq req, String publisher) {
        Announcement a = new Announcement();
        a.setId(idGen.next("A"));
        a.setTenantId(tenantId);
        a.setKind(req.getKind() == null ? "公告" : req.getKind());
        a.setTitle(req.getTitle());
        a.setContent(req.getContent());
        a.setPinned(Boolean.TRUE.equals(req.getPinned()));
        a.setStatus("published");
        a.setPublishedAt(LocalDateTime.now());
        a.setPublisher(publisher);
        a.setTeamId(StringUtils.hasText(req.getTeamId()) ? req.getTeamId().trim() : null);
        baseMapper.insert(a);
        return a;
    }

    @Transactional
    public boolean togglePin(String tenantId, String id, Boolean pinned) {
        Announcement a = baseMapper.selectById(id);
        if (a == null || !tenantId.equals(a.getTenantId())) return false;
        a.setPinned(pinned != null ? pinned : !Boolean.TRUE.equals(a.getPinned()));
        baseMapper.updateById(a);
        return true;
    }

    public PageResult<Moment> moments(String tenantId, int page, int size) {
        IPage<Moment> p = momentMapper.selectPage(new Page<>(page, size),
                Wrappers.lambdaQuery(Moment.class).eq(Moment::getTenantId, tenantId).orderByDesc(Moment::getTime));
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    @Transactional
    public boolean moderate(String tenantId, String id, Boolean approved) {
        Moment m = momentMapper.selectById(id);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        if (Boolean.TRUE.equals(approved)) m.setLikes((m.getLikes() == null ? 0 : m.getLikes()) + 1);
        else {
            m.setContent("[已隐藏] " + (m.getContent() == null ? "" : m.getContent()));
            m.setImages(new ArrayList<>()); // 隐藏时同步移除图片，避免正文隐藏但图片仍可见
        }
        momentMapper.updateById(m);
        return true;
    }

    /**
     * 发布动态：支持「纯文本」「纯图片」「文本+图片」。
     * 图片只接受本站上传路径，最多 9 张，杜绝外链与路径穿越。
     */
    @Transactional
    public Moment publishMoment(String tenantId, String memberId, String text, List<String> images) {
        String content = text == null ? "" : text.trim();
        List<String> safeImages = new ArrayList<>();
        if (images != null) {
            if (images.size() > MAX_IMAGES) throw new com.ninja.family.common.BusinessException(4000, 400, "动态最多上传 9 张图片");
            for (String url : images) {
                if (url == null || url.isBlank()) continue;
                String trimmed = url.trim();
                if (!MOMENT_IMAGE.matcher(trimmed).matches()) {
                    throw new com.ninja.family.common.BusinessException(4000, 400, "图片地址不合法，请重新上传");
                }
                safeImages.add(trimmed);
            }
        }
        if (content.isEmpty() && safeImages.isEmpty()) return null;

        Moment m = new Moment();
        m.setId(idGen.next("P", 4));
        m.setTenantId(tenantId);
        m.setMemberId(memberId);
        m.setContent(content);
        m.setImages(safeImages);
        m.setTime(LocalDateTime.now());
        m.setLikes(0);
        m.setComments(new ArrayList<>());
        momentMapper.insert(m);
        return m;
    }

    /**
     * 删除自己发布的动态：严格校验租户 + 作者归属，他人动态一律返回 false，不可删除。
     */
    @Transactional
    public boolean deleteMoment(String tenantId, String memberId, String id) {
        Moment m = momentMapper.selectById(id);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        if (!java.util.Objects.equals(memberId, m.getMemberId())) return false;
        return momentMapper.deleteById(id) > 0;
    }

    /**
     * 点赞切换：前端用 localStorage 按 memberId+动态ID 判重并传来 liked 意图，后端只增减计数。
     * 应用账号无 DDL 权限，无法持久化点赞人名单，故判重在前端、计数在后端（下限 0 防负数）。
     */
    @Transactional
    public Map<String, Object> toggleLike(String tenantId, String id, boolean liked) {
        Moment m = momentMapper.selectById(id);
        if (m == null || !tenantId.equals(m.getTenantId())) return null;
        int likes = m.getLikes() == null ? 0 : m.getLikes();
        likes = liked ? likes + 1 : Math.max(0, likes - 1);
        m.setLikes(likes);
        momentMapper.updateById(m);
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("likes", likes);
        result.put("liked", liked);
        return result;
    }

    @Transactional
    public boolean comment(String tenantId, String id, String name, String text) {
        if (text == null || text.isBlank()) return false;
        Moment m = momentMapper.selectById(id);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        if (m.getComments() == null) m.setComments(new ArrayList<>());
        Moment.Comment c = new Moment.Comment();
        c.setName(name == null || name.isBlank() ? "成员" : name);
        c.setText(text.trim());
        m.getComments().add(c);
        momentMapper.updateById(m);
        return true;
    }
}
