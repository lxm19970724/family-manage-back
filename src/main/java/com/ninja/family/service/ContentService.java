package com.ninja.family.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ninja.family.common.BusinessException;
import com.ninja.family.common.PageResult;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Announcement;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.Moment;
import com.ninja.family.entity.MomentComment;
import com.ninja.family.entity.MomentLike;
import com.ninja.family.mapper.AnnouncementMapper;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.MomentCommentMapper;
import com.ninja.family.mapper.MomentLikeMapper;
import com.ninja.family.mapper.MomentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ContentService extends ServiceImpl<AnnouncementMapper, Announcement> {
    private final MomentMapper momentMapper;
    private final MomentLikeMapper likeMapper;
    private final MomentCommentMapper commentMapper;
    private final MemberMapper memberMapper;
    private final IdGenerator idGen;

    private static final Pattern MOMENT_IMAGE = Pattern.compile("^/api/files/moments/[A-Za-z0-9_.-]+$");
    private static final int MAX_IMAGES = 9;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ------------------------------------------------------------------
    // 公告（原样保留）
    // ------------------------------------------------------------------
    public PageResult<Announcement> announcements(String tenantId, String status, String kind,
                                                  int page, int size, String myTeamId) {
        var qw = Wrappers.lambdaQuery(Announcement.class).eq(Announcement::getTenantId, tenantId);
        if (StringUtils.hasText(status) && !"all".equals(status)) qw.eq(Announcement::getStatus, status);
        if (StringUtils.hasText(kind) && !"all".equals(kind)) qw.eq(Announcement::getKind, kind);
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
        return baseMapper.updateById(a) > 0;
    }

    // ------------------------------------------------------------------
    // 动态列表：装配点赞人昵称与评论明细（来自关联表，非 comments_json）
    // ------------------------------------------------------------------
    public PageResult<Moment> moments(String tenantId, int page, int size, String myMemberId) {
        IPage<Moment> p = momentMapper.selectPage(new Page<>(page, size),
                Wrappers.lambdaQuery(Moment.class).eq(Moment::getTenantId, tenantId).orderByDesc(Moment::getTime));
        List<Moment> list = p.getRecords();
        if (!list.isEmpty()) {
            List<String> ids = list.stream().map(Moment::getId).collect(Collectors.toList());
            List<MomentLike> allLikes = likeMapper.selectList(
                    Wrappers.lambdaQuery(MomentLike.class)
                            .eq(MomentLike::getTenantId, tenantId)
                            .in(MomentLike::getMomentId, ids)
                            .orderByAsc(MomentLike::getCreatedAt));
            Map<String, List<String>> likesByMoment = allLikes.stream()
                    .collect(Collectors.groupingBy(MomentLike::getMomentId,
                            Collectors.mapping(MomentLike::getMemberName, Collectors.toList())));
            Map<String, Boolean> myLikedSet = allLikes.stream()
                    .filter(l -> l.getMemberId() != null && l.getMemberId().equals(myMemberId))
                    .collect(Collectors.toMap(MomentLike::getMomentId, l -> true, (a, b) -> a));
            Map<String, List<Moment.Comment>> commentsByMoment = commentMapper.selectList(
                            Wrappers.lambdaQuery(MomentComment.class)
                                    .eq(MomentComment::getTenantId, tenantId)
                                    .in(MomentComment::getMomentId, ids)
                                    .orderByAsc(MomentComment::getCreatedAt))
                    .stream()
                    .collect(Collectors.groupingBy(MomentComment::getMomentId,
                            Collectors.mapping(this::toComment, Collectors.toList())));
            // 作者昵称 / 头像：批量查成员表，展示名优先，避免前端只能拿 memberId 兜底
            List<String> authorIds = list.stream().map(Moment::getMemberId)
                    .filter(Objects::nonNull).distinct().collect(Collectors.toList());
            Map<String, Member> authors = authorIds.isEmpty() ? Collections.emptyMap()
                    : memberMapper.selectList(Wrappers.lambdaQuery(Member.class)
                            .eq(Member::getTenantId, tenantId).in(Member::getId, authorIds))
                            .stream().collect(Collectors.toMap(Member::getId, a -> a, (a, b) -> a));
            for (Moment m : list) {
                m.setLikedBy(likesByMoment.getOrDefault(m.getId(), Collections.emptyList()));
                m.setLikedByMe(myLikedSet.getOrDefault(m.getId(), false));
                m.setComments(commentsByMoment.getOrDefault(m.getId(), Collections.emptyList()));
                Member author = authors.get(m.getMemberId());
                m.setMemberName(author == null ? null
                        : (StringUtils.hasText(author.getNameDisplay()) ? author.getNameDisplay() : author.getName()));
                m.setMemberAvatar(author == null ? null : author.getAvatar());
            }
        }
        return PageResult.of(list, p.getTotal(), page, size);
    }

    private Moment.Comment toComment(MomentComment c) {
        Moment.Comment vo = new Moment.Comment();
        vo.setMemberId(c.getMemberId());
        vo.setName(c.getMemberName());
        vo.setText(c.getContent());
        vo.setTime(c.getCreatedAt() == null ? "" : c.getCreatedAt().format(TIME_FMT));
        return vo;
    }

    /** 动态隐藏前缀：以正文前缀作为隐藏状态标记（兼容历史数据，无需加表字段） */
    private static final String HIDDEN_PREFIX = "[已隐藏] ";

    /**
     * 动态展示开关：approved=false 隐藏；approved=true 恢复展示。
     * 隐藏只加一层前缀作为标记，绝不删正文/图片——点赞有独立接口 /me/moments/{id}/like，
     * 这里不再承担点赞语义，因此可安全做成可逆开关（幂等，重复点不会叠加前缀）。
     */
    @Transactional
    public boolean moderate(String tenantId, String id, Boolean approved) {
        Moment m = momentMapper.selectById(id);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        String content = m.getContent() == null ? "" : m.getContent();
        if (Boolean.TRUE.equals(approved)) {
            // 恢复展示：剥掉所有历史叠加的前缀，正文与配图原样保留
            while (content.startsWith(HIDDEN_PREFIX)) content = content.substring(HIDDEN_PREFIX.length());
        } else {
            // 隐藏：只加一层前缀（已隐藏则不动），正文与配图保留以便恢复
            if (!content.startsWith(HIDDEN_PREFIX)) content = HIDDEN_PREFIX + content;
        }
        m.setContent(content);
        return momentMapper.updateById(m) > 0;
    }

    /** 发布动态：支持纯文本 / 纯图片 / 文本+图片，图片限本站路径最多 9 张。 */
    @Transactional
    public Moment publishMoment(String tenantId, String memberId, String text, List<String> images) {
        String content = text == null ? "" : text.trim();
        List<String> safeImages = new ArrayList<>();
        if (images != null) {
            for (String url : images) {
                if (url == null || url.isBlank()) continue;
                String trimmed = url.trim();
                if (!MOMENT_IMAGE.matcher(trimmed).matches()) {
                    throw new BusinessException(4000, 400, "图片地址不合法，请重新上传");
                }
                safeImages.add(trimmed);
            }
            if (safeImages.size() > MAX_IMAGES) throw new BusinessException(4000, 400, "动态最多上传 9 张图片");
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
        m.setLikedBy(new ArrayList<>());
        m.setComments(new ArrayList<>());
        momentMapper.insert(m);
        return m;
    }

    /** 删除自己发布的动态：严格校验租户 + 作者归属，并级联清理点赞/评论明细。 */
    @Transactional
    public boolean deleteMoment(String tenantId, String memberId, String id) {
        Moment m = momentMapper.selectById(id);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        if (!Objects.equals(memberId, m.getMemberId())) return false;
        likeMapper.delete(Wrappers.lambdaQuery(MomentLike.class)
                .eq(MomentLike::getTenantId, tenantId).eq(MomentLike::getMomentId, id));
        commentMapper.delete(Wrappers.lambdaQuery(MomentComment.class)
                .eq(MomentComment::getTenantId, tenantId).eq(MomentComment::getMomentId, id));
        return momentMapper.deleteById(id) > 0;
    }

    /**
     * 点赞切换：以 t_moment_like 明细为准，唯一键保证一人一赞；t_moment.likes 计数同步维护。
     * 前端不再需要 localStorage 判重——跨设备、跨账号都以此表为准。
     * @param liked true=点赞（已赞则幂等不重复加），false=取消（未赞则幂等不重复减）
     */
    @Transactional
    public Map<String, Object> toggleLike(String tenantId, String id, boolean liked,
                                          String memberId, String memberName) {
        Moment m = momentMapper.selectById(id);
        if (m == null || !tenantId.equals(m.getTenantId())) return null;
        var existed = likeMapper.selectOne(Wrappers.lambdaQuery(MomentLike.class)
                .eq(MomentLike::getTenantId, tenantId)
                .eq(MomentLike::getMomentId, id)
                .eq(MomentLike::getMemberId, memberId));

        int likes = m.getLikes() == null ? 0 : m.getLikes();
        boolean changed = false;
        if (liked && existed == null) {
            MomentLike row = new MomentLike();
            row.setId(idGen.next("L", 5));
            row.setTenantId(tenantId);
            row.setMomentId(id);
            row.setMemberId(memberId);
            row.setMemberName(StringUtils.hasText(memberName) ? memberName : "成员");
            row.setCreatedAt(LocalDateTime.now());
            likeMapper.insert(row);
            likes++;
            changed = true;
        } else if (!liked && existed != null) {
            likeMapper.deleteById(existed.getId());
            likes = Math.max(0, likes - 1);
            changed = true;
        }
        if (changed) {
            m.setLikes(likes);
            momentMapper.updateById(m);
        }
        return Map.of("likes", likes, "liked", liked);
    }

    /** 评论落库到 t_moment_comment，不再写 comments_json。 */
    @Transactional
    public boolean comment(String tenantId, String id, String memberId, String name, String text) {
        if (text == null || text.isBlank()) return false;
        Moment m = momentMapper.selectById(id);
        if (m == null || !tenantId.equals(m.getTenantId())) return false;
        MomentComment c = new MomentComment();
        c.setId(idGen.next("C", 5));
        c.setTenantId(tenantId);
        c.setMomentId(id);
        c.setMemberId(memberId);
        c.setMemberName(name == null || name.isBlank() ? "成员" : name);
        c.setContent(text.trim());
        c.setCreatedAt(LocalDateTime.now());
        return commentMapper.insert(c) > 0;
    }
}
