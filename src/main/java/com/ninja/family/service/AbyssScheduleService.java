package com.ninja.family.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.common.BusinessException;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Announcement;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.TenantConfig;
import com.ninja.family.mapper.AnnouncementMapper;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.TenantConfigMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 深渊排班：队伍配置 + 成员分队 + 队长。
 * 队伍存 t_tenant_config.teams_json；成员 team/captain 存 t_member。
 * 每队上限固定 10 人（含队长），下限不限——与前端展示口径一致。
 * 所有写操作由 Controller 层 require("abyss") 保证仅家族管理角色可用。
 */
@Service
@RequiredArgsConstructor
public class AbyssScheduleService {
    /** 每队名额上限（含队长），固定 10 */
    public static final int TEAM_SIZE_LIMIT = 10;

    private final TenantConfigMapper configMapper;
    private final MemberMapper memberMapper;
    private final AnnouncementMapper announcementMapper;
    private final IdGenerator idGen;

    /** 管理端：队伍列表（带成员、队长、出勤） */
    public List<TeamView> teams(String tenantId) {
        TenantConfig cfg = config(tenantId);
        List<Member> active = activeMembers(tenantId);
        List<TeamView> views = new ArrayList<>();
        for (TenantConfig.Team t : cfg.getTeams() == null ? List.<TenantConfig.Team>of() : cfg.getTeams()) {
            views.add(buildView(t, active));
        }
        return views;
    }

    /** 成员端：只看自己所在队伍 + 队长，绝不返回其他队伍 */
    public TeamView myTeam(String tenantId, String account, String memberId) {
        Member me = findMe(tenantId, account, memberId);
        if (me == null || !StringUtils.hasText(me.getTeam())) return null;
        TenantConfig cfg = config(tenantId);
        TenantConfig.Team t = (cfg.getTeams() == null ? List.<TenantConfig.Team>of() : cfg.getTeams())
                .stream().filter(x -> me.getTeam().equals(x.getId())).findFirst().orElse(null);
        if (t == null) return null;
        TeamView view = buildView(t, activeMembers(tenantId));
        view.setMe(buildBrief(me));
        return view;
    }

    @Transactional
    public TenantConfig.Team add(String tenantId, BizDtos.TeamReq req) {
        String name = req == null ? null : trim(req.getName());
        if (!StringUtils.hasText(name)) throw new BusinessException("队伍名称不能为空");
        TenantConfig cfg = config(tenantId);
        if (cfg.getTeams() == null) cfg.setTeams(new ArrayList<>());
        if (cfg.getTeams().stream().anyMatch(t -> name.equals(trim(t.getName())))) {
            throw new BusinessException("队伍名称已存在");
        }
        TenantConfig.Team t = new TenantConfig.Team();
        t.setId(idGen.next("TT"));
        t.setName(name);
        t.setNote(req.getNote() == null ? "" : req.getNote().trim());
        cfg.getTeams().add(t);
        save(cfg);
        return t;
    }

    @Transactional
    public TenantConfig.Team update(String tenantId, String teamId, BizDtos.TeamReq req) {
        TenantConfig cfg = config(tenantId);
        TenantConfig.Team t = findTeam(cfg, teamId);
        if (req != null && StringUtils.hasText(req.getName())) {
            String name = trim(req.getName());
            if (cfg.getTeams().stream().anyMatch(x -> !teamId.equals(x.getId()) && name.equals(trim(x.getName())))) {
                throw new BusinessException("队伍名称已存在");
            }
            t.setName(name);
        }
        if (req != null && req.getNote() != null) t.setNote(req.getNote().trim());
        save(cfg);
        return t;
    }

    /** 删除队伍：同时清空该队成员的队伍归属与队长标记（档案保留） */
    @Transactional
    public boolean delete(String tenantId, String teamId) {
        TenantConfig cfg = config(tenantId);
        boolean removed = cfg.getTeams() != null && cfg.getTeams().removeIf(t -> teamId.equals(t.getId()));
        if (!removed) return false;
        save(cfg);
        for (Member m : memberMapper.selectList(Wrappers.lambdaQuery(Member.class)
                .eq(Member::getTenantId, tenantId).eq(Member::getTeam, teamId))) {
            m.setTeam(null);
            m.setCaptain(false);
            memberMapper.updateById(m);
        }
        return true;
    }

    /** 清空队伍成员：保留队伍本身，仅移除全部成员的队伍归属与队长标记（档案保留） */
    @Transactional
    public BizDtos.Result clearMembers(String tenantId, String teamId) {
        TenantConfig cfg = config(tenantId);
        if (findTeam(cfg, teamId) == null) return BizDtos.Result.of(false, "队伍不存在");
        List<Member> members = memberMapper.selectList(Wrappers.lambdaQuery(Member.class)
                .eq(Member::getTenantId, tenantId).eq(Member::getTeam, teamId));
        for (Member m : members) {
            m.setTeam(null);
            m.setCaptain(false);
            memberMapper.updateById(m);
        }
        return BizDtos.Result.of(true, "已清空 " + members.size() + " 名成员的排班");
    }

    /** 分配成员：成员从原队伍自动移出；目标队超过 10 人则整批拒绝；队长不会被自动换掉 */
    @Transactional
    public BizDtos.Result assign(String tenantId, String teamId, List<String> memberIds) {
        TenantConfig cfg = config(tenantId);
        if (findTeam(cfg, teamId) == null) return BizDtos.Result.of(false, "队伍不存在");
        List<String> ids = memberIds == null ? List.of() : memberIds.stream().filter(StringUtils::hasText).distinct().toList();

        List<Member> all = memberMapper.selectList(Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId));
        Set<String> idSet = new HashSet<>(ids);
        long current = all.stream().filter(m -> teamId.equals(m.getTeam()) && !idSet.contains(m.getId())).count();
        int limit = teamSizeLimit(cfg);
        if (current + ids.size() > limit) {
            return BizDtos.Result.of(false, "每队最多 " + limit + " 人（含队长），当前调整后会超过上限");
        }
        Map<String, Member> byId = all.stream().collect(Collectors.toMap(Member::getId, m -> m, (a, b) -> a, LinkedHashMap::new));
        List<String> invalid = ids.stream().filter(id -> !byId.containsKey(id)
                || !isActive(byId.get(id))).toList();
        if (!invalid.isEmpty()) return BizDtos.Result.of(false, "存在无效或非在编成员，分配已取消");

        // 跨队调动的原队长自动卸任（队长只在自己所属队伍有效）
        for (String id : ids) {
            Member m = byId.get(id);
            if (Boolean.TRUE.equals(m.getCaptain()) && !teamId.equals(m.getTeam())) {
                m.setCaptain(false);
                memberMapper.updateById(m);
            }
        }
        // 统一设置目标队伍，保证一人一队
        for (String id : ids) {
            Member m = byId.get(id);
            m.setTeam(teamId);
            memberMapper.updateById(m);
        }
        return BizDtos.Result.of(true, "已分配 " + ids.size() + " 人到队伍");
    }

    /** 兼容旧调用：不传自定义文案，走后端默认公告 */
    @Transactional
    public BizDtos.Result setCaptain(String tenantId, String teamId, String memberId) {
        return setCaptain(tenantId, teamId, memberId, null, null);
    }

    /**
     * 队长转让校验（普通成员走此路径；家族管理由 Controller 的 abyss 权限放行，不经过这里）。
     * 仅当操作者本人是「目标队伍的现任队长」时允许转让，避免普通成员互相乱改队长。
     */
    public void assertCaptainTransferAllowed(String tenantId, String teamId, String account, String operatorMemberId) {
        Member me = findMe(tenantId, account, operatorMemberId);
        if (me == null || !isActive(me)) {
            throw BusinessException.forbidden("成员身份未登记，无法转让队长");
        }
        if (!teamId.equals(me.getTeam()) || !Boolean.TRUE.equals(me.getCaptain())) {
            throw BusinessException.forbidden("只有本队现任队长可以转让队长");
        }
    }

    /**
     * 设置队长：目标必须在本队且在职；同队其他队长标记自动清除。
     * 队长真实发生变动时，自动发布一条「仅本队可见」的公告（文案由前端预填、家族管理可修改）。
     */
    @Transactional
    public BizDtos.Result setCaptain(String tenantId, String teamId, String memberId,
                                     String noticeTitle, String noticeContent) {
        TenantConfig cfg = config(tenantId);
        TenantConfig.Team team = findTeam(cfg, teamId);
        if (team == null) return BizDtos.Result.of(false, "队伍不存在");
        if (!StringUtils.hasText(memberId)) return BizDtos.Result.of(false, "请选择队长");
        Member target = memberMapper.selectById(memberId);
        if (target == null || !tenantId.equals(target.getTenantId()) || !isActive(target)) {
            return BizDtos.Result.of(false, "该成员不存在或非在编");
        }
        if (!teamId.equals(target.getTeam())) {
            return BizDtos.Result.of(false, "队长必须先在队伍成员列表中");
        }
        List<Member> teamMembers = memberMapper.selectList(Wrappers.lambdaQuery(Member.class)
                .eq(Member::getTenantId, tenantId).eq(Member::getTeam, teamId));
        Member oldCaptain = teamMembers.stream().filter(m -> Boolean.TRUE.equals(m.getCaptain())).findFirst().orElse(null);
        // 清掉本队所有队长标记
        for (Member m : teamMembers) {
            boolean captain = memberId.equals(m.getId());
            if (Boolean.TRUE.equals(m.getCaptain()) != captain) {
                m.setCaptain(captain);
                memberMapper.updateById(m);
            }
        }
        // 真正换人才发公告（首次设置也发；重复点同一人保持幂等、不刷屏）
        boolean changed = oldCaptain == null || !memberId.equals(oldCaptain.getId());
        if (changed) {
            publishCaptainChangeNotice(tenantId, team, oldCaptain, target, noticeTitle, noticeContent);
        }
        return BizDtos.Result.of(true, changed ? "队长已更新，已发布队内公告" : "队长未变动");
    }

    /** 默认公告文案：{队名}队长本周暂时调整为“{新队长}”，由“{新队长}”建深渊队伍，望周知。 */
    static String defaultNoticeContent(String teamName, String newCaptainName) {
        return teamName + "队长本周暂时调整为“" + newCaptainName + "”，由“" + newCaptainName + "”建深渊队伍，望周知。";
    }

    private void publishCaptainChangeNotice(String tenantId, TenantConfig.Team team,
                                            Member oldCaptain, Member newCaptain,
                                            String noticeTitle, String noticeContent) {
        String newName = displayName(newCaptain);
        String oldName = oldCaptain == null ? "暂未设置" : displayName(oldCaptain);
        String content = StringUtils.hasText(noticeContent) ? noticeContent.trim()
                : defaultNoticeContent(team.getName(), newName);
        String title = StringUtils.hasText(noticeTitle) ? noticeTitle.trim()
                : team.getName() + "队长变动通知";
        // 默认文案之外补一句原队长信息，便于队员知晓交接（管理员自定义文案时不追加）
        if (!StringUtils.hasText(noticeContent)) {
            content = content + "（原队长：" + oldName + "）";
        }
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
        a.setTag("深渊排班");
        a.setTeamId(team.getId()); // 仅本队成员 + 管理端可见
        announcementMapper.insert(a);
    }

    private static String displayName(Member m) {
        return StringUtils.hasText(m.getNameDisplay()) ? m.getNameDisplay()
                : (StringUtils.hasText(m.getName()) ? m.getName() : m.getAccount());
    }

    // ---------------- 内部方法 ----------------

    /** 每队人数上限：家族设置可配，未配置时沿用默认值 10。 */
    private int teamSizeLimit(TenantConfig cfg) {
        if (cfg == null || cfg.getThresholds() == null) return TEAM_SIZE_LIMIT;
        return cfg.getThresholds().filled().getTeamSizeLimit();
    }

    private TenantConfig config(String tenantId) {
        TenantConfig c = configMapper.selectById(tenantId);
        if (c == null) {
            c = new TenantConfig();
            c.setId(tenantId);
            c.setTenantId(tenantId);
            c.setTeams(new ArrayList<>());
        }
        return c;
    }

    private void save(TenantConfig cfg) {
        if (cfg.getId() == null || configMapper.selectById(cfg.getId()) == null) configMapper.insert(cfg);
        else configMapper.updateById(cfg);
    }

    private TenantConfig.Team findTeam(TenantConfig cfg, String teamId) {
        if (cfg.getTeams() == null) return null;
        return cfg.getTeams().stream().filter(t -> teamId.equals(t.getId())).findFirst().orElse(null);
    }

    private List<Member> activeMembers(String tenantId) {
        return memberMapper.selectList(Wrappers.lambdaQuery(Member.class)
                .eq(Member::getTenantId, tenantId)).stream().filter(this::isActive).toList();
    }

    private boolean isActive(Member m) {
        return m != null && !"left".equals(m.getStatus()) && !"removed".equals(m.getStatus())
                && !"inactive".equals(m.getAccountStatus());
    }

    private Member findMe(String tenantId, String account, String memberId) {
        if (StringUtils.hasText(account)) {
            Member m = memberMapper.selectOne(Wrappers.lambdaQuery(Member.class)
                    .eq(Member::getTenantId, tenantId).eq(Member::getAccount, account).last("limit 1"));
            if (m != null) return m;
        }
        return StringUtils.hasText(memberId) ? memberMapper.selectById(memberId) : null;
    }

    private TeamView buildView(TenantConfig.Team t, List<Member> active) {
        List<Member> members = active.stream().filter(m -> t.getId().equals(m.getTeam()))
                .sorted(Comparator.comparing((Member m) -> !Boolean.TRUE.equals(m.getCaptain()))).toList();
        TeamView v = new TeamView();
        v.setId(t.getId());
        v.setName(t.getName());
        v.setNote(t.getNote());
        v.setMembers(members.stream().map(this::buildBrief).toList());
        v.setCaptain(members.stream().filter(m -> Boolean.TRUE.equals(m.getCaptain())).findFirst()
                .map(this::buildBrief).orElse(null));
        v.setCount(members.size());
        v.setAttendance((int) members.stream().filter(m -> m.getChallengeCount() != null && m.getChallengeCount() > 0).count());
        return v;
    }

    private MemberBrief buildBrief(Member m) {
        MemberBrief b = new MemberBrief();
        b.setId(m.getId());
        b.setAccount(m.getAccount());
        b.setName(m.getNameDisplay() != null ? m.getNameDisplay() : m.getName());
        b.setCaptain(Boolean.TRUE.equals(m.getCaptain()));
        b.setChallengeCount(m.getChallengeCount() == null ? 0 : m.getChallengeCount());
        return b;
    }

    private String trim(String s) { return s == null ? null : s.trim(); }

    /** 队伍视图（管理端全量 / 成员端仅自己队伍） */
    @Data
    public static class TeamView {
        private String id;
        private String name;
        private String note;
        private List<MemberBrief> members = new ArrayList<>();
        private MemberBrief captain;
        private MemberBrief me;
        private int count;
        private int attendance;
    }

    @Data
    public static class MemberBrief {
        private String id;
        private String account;
        private String name;
        private boolean captain;
        private int challengeCount;
    }
}
