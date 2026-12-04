package com.ninja.family.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.entity.*;
import com.ninja.family.mapper.*;
import com.ninja.family.security.AccessControl;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** 聚合统计：后端直接出，替代前端拉全量内存计算 */
@Service
@RequiredArgsConstructor
public class DashboardService {
    private final MemberMapper memberMapper;
    private final AbyssReportMapper reportMapper;
    private final SettledWeekMapper settledMapper;
    private final RedemptionMapper redemptionMapper;
    private final PointLedgerMapper ledgerMapper;
    private final AnnouncementMapper announcementMapper;
    private final TenantMapper tenantMapper;
    private final MemberService memberService;

    @Data
    public static class FamilyDashboard {
        private long memberCount;
        private long qualified;
        private long absent;
        private long pendingRedeem;
        private long draftAnnouncement;
        private String reportWeek;
        private Map<String, Long> roleDistribution;
        private List<PointTrend> pointsTrend7d;
        private List<Todo> todos;
    }

    @Data
    public static class PointTrend {
        private String date;
        private long points;
    }

    @Data
    public static class Todo {
        private String label;
        private long count;
        private String path;
    }

    public FamilyDashboard family(String tenantId) {
        FamilyDashboard d = new FamilyDashboard();
        List<Member> members = memberMapper.selectList(Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId));
        d.setMemberCount(members.size());
        d.setRoleDistribution(members.stream().collect(Collectors.groupingBy(
                m -> m.getRole() == null ? "member" : m.getRole(), Collectors.counting())));

        AbyssReport report = reportMapper.selectOne(Wrappers.lambdaQuery(AbyssReport.class)
                .eq(AbyssReport::getTenantId, tenantId).orderByDesc(AbyssReport::getUploadedAt).last("limit 1"));
        if (report != null && report.getRows() != null) {
            d.setReportWeek(report.getWeek());
            d.setQualified(report.getRows().stream().filter(r -> Boolean.TRUE.equals(r.getQualified())).count());
            d.setAbsent(report.getRows().stream().filter(r -> Boolean.TRUE.equals(r.getAbsent())).count());
        }
        d.setPendingRedeem(redemptionMapper.selectCount(Wrappers.lambdaQuery(Redemption.class)
                .eq(Redemption::getTenantId, tenantId).eq(Redemption::getStatus, "pending")));
        d.setDraftAnnouncement(announcementMapper.selectCount(Wrappers.lambdaQuery(Announcement.class)
                .eq(Announcement::getTenantId, tenantId).eq(Announcement::getStatus, "draft")));

        List<PointLedger> ledgers = ledgerMapper.selectList(Wrappers.lambdaQuery(PointLedger.class)
                .eq(PointLedger::getTenantId, tenantId));
        Map<String, Long> byDay = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            byDay.put(LocalDate.now().minusDays(i).toString(), 0L);
        }
        for (PointLedger l : ledgers) {
            if (l.getTime() == null || l.getAmount() == null) continue;
            String day = l.getTime().toLocalDate().toString();
            byDay.merge(day, l.getAmount().longValue(), Long::sum);
        }
        List<PointTrend> trends = new ArrayList<>();
        byDay.forEach((day, pts) -> { PointTrend t = new PointTrend(); t.setDate(day); t.setPoints(pts); trends.add(t); });
        d.setPointsTrend7d(trends);

        List<Todo> todos = new ArrayList<>();
        todos.add(todo("待审核兑换", d.getPendingRedeem(), "/redemptions"));
        todos.add(todo("战报待结算", unsettledReports(tenantId), "/records"));
        todos.add(todo("草稿公告", d.getDraftAnnouncement(), "/content"));
        d.setTodos(todos);
        return d;
    }

    /** 尚未结算的战报份数：按战报周次与 t_settled_week 比对 */
    private long unsettledReports(String tenantId) {
        Set<String> settledWeeks = settledMapper.selectList(Wrappers.lambdaQuery(SettledWeek.class)
                .eq(SettledWeek::getTenantId, tenantId)).stream()
                .map(SettledWeek::getWeek).filter(Objects::nonNull).collect(Collectors.toSet());
        return reportMapper.selectList(Wrappers.lambdaQuery(AbyssReport.class)
                .eq(AbyssReport::getTenantId, tenantId)).stream()
                .filter(r -> r.getWeek() == null || !settledWeeks.contains(r.getWeek()))
                .count();
    }

    private Todo todo(String label, long count, String path) {
        Todo t = new Todo(); t.setLabel(label); t.setCount(count); t.setPath(path); return t;
    }

    @Data
    public static class AdminDashboard {
        private long memberCount;
        private long managerCount;
        private long pending;
        private String subscriptionStatus;
    }

    public AdminDashboard admin(String tenantId) {
        AdminDashboard d = new AdminDashboard();
        List<Member> members = memberMapper.selectList(Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId));
        d.setMemberCount(members.size());
        d.setManagerCount(members.stream().filter(m -> m.getRole() != null && !AccessControl.ROLE_MEMBER.equals(m.getRole())).count());
        d.setPending(redemptionMapper.selectCount(Wrappers.lambdaQuery(Redemption.class)
                .eq(Redemption::getTenantId, tenantId).eq(Redemption::getStatus, "pending")));
        Tenant t = tenantMapper.selectById(tenantId);
        d.setSubscriptionStatus(t == null ? "unknown" : t.getStatus());
        return d;
    }

    @Data
    public static class MeOverview {
        private Member me;
        private long totalMembers;
        private long provinceCount;
        private long cityCount;
        private double fillRate;
        private List<ProvinceCount> countByProvince;
        private String registrationRegion;
    }

    @Data
    public static class ProvinceCount {
        private String province;
        private long count;
    }

    public MeOverview meOverview(String tenantId, String account) {
        MeOverview o = new MeOverview();
        List<Member> members = memberMapper.selectList(Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId));
        o.setMe(memberService.findByAccount(tenantId, account));
        o.setTotalMembers(members.size());
        Set<String> provinces = members.stream().map(Member::getProvince).filter(s -> s != null && !s.isBlank()).collect(Collectors.toSet());
        Set<String> cities = members.stream().map(Member::getCity).filter(s -> s != null && !s.isBlank()).collect(Collectors.toSet());
        o.setProvinceCount(provinces.size());
        o.setCityCount(cities.size());
        long filled = members.stream().filter(m -> StringUtilsAll(m.getProvince()) && StringUtilsAll(m.getCity()) && StringUtilsAll(m.getDistrict())).count();
        o.setFillRate(members.isEmpty() ? 0 : Math.round(filled * 100.0 / members.size() * 100) / 100.0);
        Map<String, Long> grouped = members.stream().filter(m -> StringUtilsAll(m.getProvince()))
                .collect(Collectors.groupingBy(Member::getProvince, Collectors.counting()));
        List<ProvinceCount> pc = new ArrayList<>();
        grouped.forEach((p, c) -> { ProvinceCount x = new ProvinceCount(); x.setProvince(p); x.setCount(c); pc.add(x); });
        o.setCountByProvince(pc);
        Tenant t = tenantMapper.selectById(tenantId);
        o.setRegistrationRegion(t == null ? null : t.getRegistrationRegion());
        return o;
    }

    private boolean StringUtilsAll(String s) { return s != null && !s.isBlank(); }
}
