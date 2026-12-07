package com.ninja.family.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.common.BusinessException;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.*;
import com.ninja.family.mapper.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 深渊战报与结算。结算幂等由 t_settled_week(tenant_id, week) 唯一索引 + 事务保证。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AbyssService {
    private static final Pattern NAME_UID = Pattern.compile("^(.*?)[（(]\\s*(\\d{5,})\\s*[）)]\\s*$");
    private static final Pattern UID_DIGITS = Pattern.compile("\\d{5,}");
    /** 战报文件名中的挑战日期：2026-11-27_深渊战报.xlsx / 2026年11月27日.xlsx / 2026_11_27.xlsx */
    private static final Pattern FILE_DATE = Pattern.compile("(20\\d{2})[-_.年](\\d{1,2})[-_.月]?(\\d{1,2})");

    private final AbyssReportMapper reportMapper;
    private final SettledWeekMapper settledMapper;
    private final PointRuleMapper ruleMapper;
    private final PointLedgerMapper ledgerMapper;
    private final MemberMapper memberMapper;
    private final MemberService memberService;
    private final TenantConfigMapper configMapper;
    private final IdGenerator idGen;
    private final RuleEngineService ruleEngine;

    /**
     * 深渊挑战固定每周五进行：一份战报归属其「战报日期」所在周最近的周五（含当天/之前）。
     * 战报日期优先取文件名中的挑战日期，兼容历史战报 date 字段/上传日。
     */
    public static LocalDate fridayOf(AbyssReport report) {
        return fridayOfDate(dateOf(report));
    }

    /** 当前日期之前（含当天）最近的一个周五 */
    private static LocalDate currentFriday() {
        LocalDate today = LocalDate.now();
        return today.minusDays((today.getDayOfWeek().getValue() - 5 + 7) % 7);
    }

    /** 从文件名解析深渊挑战日期；解析失败返回 null */
    public static LocalDate parseReportDate(String text) {
        if (text == null || text.isBlank()) return null;
        Matcher m = FILE_DATE.matcher(text);
        if (!m.find()) return null;
        try {
            return LocalDate.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
        } catch (Exception e) {
            return null;
        }
    }

    /** 战报归属日期：文件名日期优先（权威），其次 date 字段，最后上传日期 */
    public static LocalDate dateOf(AbyssReport report) {
        LocalDate fromFile = parseReportDate(report.getFile());
        if (fromFile != null) return fromFile;
        try {
            if (org.springframework.util.StringUtils.hasText(report.getDate())) {
                return LocalDate.parse(report.getDate().trim().substring(0, 10));
            }
        } catch (Exception ignored) {
            // 回退到上传时间
        }
        return report.getUploadedAt() == null ? LocalDate.now() : report.getUploadedAt().toLocalDate();
    }

    /** 战报日期对应的周五（自动触发幂等键仍沿用归属周五口径） */
    private static LocalDate fridayOfDate(LocalDate date) {
        int daysBack = (date.getDayOfWeek().getValue() - 5 + 7) % 7;
        return date.minusDays(daysBack);
    }

    /** 自动积分回滚范围：按文件名日期隔离，同名战报重复上传只影响自己 */
    private static String autoScope(LocalDate reportDate) {
        return "RPT|" + reportDate;
    }

    /** 全量战报（摘要体含 rows，按归属周五倒序），供家族管理员切换历史 */
    public List<AbyssReport> list(String tenantId) {
        List<AbyssReport> reports = reportMapper.selectList(Wrappers.lambdaQuery(AbyssReport.class)
                .eq(AbyssReport::getTenantId, tenantId));
        reports.forEach(r -> {
            if (r.getRows() != null) r.getRows().forEach(AbyssService::normalizeRow);
        });
        reports.sort(Comparator.comparing(AbyssService::fridayOf).reversed()
                .thenComparing(AbyssReport::getUploadedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        return reports;
    }

    /** 成员端本人历史：每期战报仅保留当前账号对应的一行，按归属周五倒序；未参与的期次跳过 */
    public List<AbyssReport> myReports(String tenantId, String account) {
        List<AbyssReport> mine = new ArrayList<>();
        if (account == null || account.isBlank()) return mine;
        for (AbyssReport report : list(tenantId)) {
            if (report.getRows() == null) continue;
            AbyssReport.AbyssRow row = report.getRows().stream()
                    .filter(r -> r != null && account.equals(r.getUid()))
                    .findFirst().orElse(null);
            if (row == null) continue;
            AbyssReport copy = new AbyssReport();
            copy.setId(report.getId());
            copy.setTitle(report.getTitle());
            copy.setFile(report.getFile());
            copy.setWeek(report.getWeek());
            copy.setDate(report.getDate());
            copy.setUploadedAt(report.getUploadedAt());
            copy.setUploadedBy(report.getUploadedBy());
            copy.setRows(List.of(row));
            mine.add(copy);
        }
        return mine;
    }

    /**
     * 默认战报：归属周五 = 当前日期之前最近的周五；若该周五未上传，则按归属周五向前顺延到最近已上传的一份。
     * 无历史战报时返回 null。
     */
    public AbyssReport latest(String tenantId) {
        List<AbyssReport> all = list(tenantId);
        if (all.isEmpty()) return null;
        LocalDate target = currentFriday();
        // list 已按归属周五倒序；挑第一份归属周五 <= target 的战报即「最近的前一个已上传周五」
        for (AbyssReport report : all) {
            if (!fridayOf(report).isAfter(target)) return report;
        }
        // 全部战报都晚于目标周五（异常/测试数据）：兜底返回最新一份
        return all.get(0);
    }

    /** 导入深渊挑战战绩表：保存为最新战报，按全表 UID 开号、退出锁定、再次出现恢复 */
    @Transactional
    public BizDtos.Result importReport(String tenantId, BizDtos.AbyssImportReq req) {
        if (req == null || req.getRows() == null || req.getRows().isEmpty()) {
            return BizDtos.Result.of(false, "战报没有数据行，导入已取消");
        }
        // 兼容「昵称（UID）」混合单元格：落库前就拆开，避免 UID 列显示整串昵称
        req.getRows().forEach(AbyssService::normalizeRow);
        String fileName = org.springframework.util.StringUtils.hasText(req.getFile())
                ? req.getFile().trim() : "深渊挑战战绩表.xlsx";
        LocalDate reportDate = parseReportDate(fileName);
        if (reportDate == null && org.springframework.util.StringUtils.hasText(req.getDate())) {
            try {
                reportDate = LocalDate.parse(req.getDate().trim().substring(0, 10));
            } catch (Exception ignored) {
                // 日期字段不可解析时按上传日兜底
            }
        }
        if (reportDate == null) reportDate = LocalDate.now();
        final LocalDate finalReportDate = reportDate;
        // 文件名带日期时以该日期为权威周次/标题，避免再被解析成 2026-11 这种月度模糊周次
        boolean datedFile = parseReportDate(fileName) != null;
        String week = datedFile || !org.springframework.util.StringUtils.hasText(req.getWeek())
                ? reportDate.toString() : req.getWeek().trim();
        String title = datedFile ? "深渊战报 · " + reportDate
                : (org.springframework.util.StringUtils.hasText(req.getTitle()) ? req.getTitle().trim() : "深渊战报 · " + week);

        // 同一挑战日期重复上传：回滚旧自动积分、删除旧战报，只保留最后一次上传的文件
        String replaceNote = "";
        List<AbyssReport> duplicates = reportMapper.selectList(Wrappers.lambdaQuery(AbyssReport.class)
                .eq(AbyssReport::getTenantId, tenantId)).stream()
                .filter(r -> finalReportDate.equals(dateOf(r)))
                .collect(java.util.stream.Collectors.toList());
        if (!duplicates.isEmpty()) {
            ruleEngine.rollback(tenantId, autoScope(reportDate));
            List<String> ids = duplicates.stream().map(AbyssReport::getId).collect(java.util.stream.Collectors.toList());
            reportMapper.deleteBatchIds(ids);
            replaceNote = " / 同日旧战报已覆盖 " + duplicates.size() + " 份";
        }

        AbyssReport report = new AbyssReport();
        report.setId(idGen.next("AR"));
        report.setTenantId(tenantId);
        report.setTitle(title);
        report.setWeek(week);
        report.setDate(reportDate.toString());
        report.setFile(fileName);
        report.setUploadedBy(org.springframework.util.StringUtils.hasText(req.getUploadedBy()) ? req.getUploadedBy().trim() : "系统");
        report.setUploadedAt(LocalDateTime.now());
        report.setRows(req.getRows());
        reportMapper.insert(report);

        Set<String> uids = new java.util.LinkedHashSet<>();
        for (AbyssReport.AbyssRow row : req.getRows()) {
            if (row != null && row.getUid() != null && !row.getUid().trim().isEmpty()) uids.add(row.getUid().trim());
        }
        String protectedUid = req.getUploadedBy();
        int created = 0, restored = 0, locked = 0;
        List<Member> current = memberMapper.selectList(
                Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId));

        // 本次战报未出现的在职成员：标记退出并锁定账号（不删档案，不锁操作人自己）
        for (Member m : current) {
            String uid = m.getAccount();
            if (uids.contains(uid)) continue;
            if (!isActive(m) || uid == null || uid.equals(protectedUid)) continue;
            m.setStatus("left");
            m.setAccountStatus("inactive");
            memberMapper.updateById(m);
            memberService.setAccountState(tenantId, uid, false, m.getId(), null, null);
            locked++;
        }

        // 战报中出现的 UID：补建成员档案、恢复退出成员、确保登录账号存在（密码=UID，仅新账号）
        for (AbyssReport.AbyssRow row : req.getRows()) {
            if (row == null || row.getUid() == null || row.getUid().trim().isEmpty()) continue;
            String uid = row.getUid().trim();
            Member m = memberService.findByAccount(tenantId, uid);
            String name = org.springframework.util.StringUtils.hasText(row.getNameDisplay()) ? row.getNameDisplay().trim()
                    : (org.springframework.util.StringUtils.hasText(row.getName()) ? row.getName().trim() : "战报成员 " + uid);
            if (m == null) {
                m = new Member();
                m.setId(idGen.next("M"));
                m.setTenantId(tenantId);
                m.setAccount(uid);
                m.setName(name);
                m.setNameDisplay(name);
                m.setRole(com.ninja.family.security.AccessControl.ROLE_MEMBER);
                m.setTitle("新锐");
                m.setPoints(0);
                m.setFrozen(0);
                m.setStatus("active");
                m.setAccountStatus("active");
                m.setJoinDate(java.time.LocalDate.now());
                m.setChallengeCount(row.getChallenges() == null ? 0 : row.getChallenges());
                m.setSource(Map.of("account", "import-abyss", "name", "excel", "role", "synthetic"));
                memberMapper.insert(m);
                created++;
            } else if (!isActive(m)) {
                m.setStatus("active");
                m.setAccountStatus("active");
                memberMapper.updateById(m);
                restored++;
            }
            memberService.setAccountState(tenantId, uid, true, m.getId(), m.getNameDisplay(), m.getRole());
        }

        // 自动触发：统一交给规则引擎（ON_UPLOAD + ON_MONTH_END，含月末请假扣分）
        String autoSummary = runAutoTriggers(tenantId, report, req.getUploadedBy());

        return BizDtos.Result.of(true,
                "战报导入完成：" + report.getRows().size() + " 行 / 补建成员 " + created + " 人（账号密码均为 UID）"
                        + " / 恢复 " + restored + " 人 / 退出锁定 " + locked + " 人" + replaceNote + autoSummary);
    }

    /**
     * 家族管理为战报行设置出勤报备标记：请假 / 未请假 / 清除。
     * 标记只影响出勤预警的展示拆分（请假 X 次 / 未请假 Y 次），不改变缺勤次数、预警等级或积分。
     */
    @Transactional
    public AbyssReport setLeaveMark(String tenantId, String reportId, String uid, String mark, String operator) {
        if (reportId == null || reportId.isBlank()) throw new BusinessException("战报不能为空");
        AbyssReport report = reportMapper.selectById(reportId.trim());
        if (report == null || !tenantId.equals(report.getTenantId())) {
            throw new BusinessException("战报不存在或不属于当前家族");
        }
        if (uid == null || uid.isBlank()) throw new BusinessException("成员 UID 不能为空");
        String normalized = mark == null || mark.isBlank() || "none".equalsIgnoreCase(mark.trim())
                ? null : mark.trim().toLowerCase(Locale.ROOT);
        if (normalized != null && !"leave".equals(normalized) && !"unexcused".equals(normalized)) {
            throw new BusinessException("出勤标记仅支持请假 / 未请假");
        }
        if (report.getRows() != null) report.getRows().forEach(AbyssService::normalizeRow);
        String target = uid.trim();
        AbyssReport.AbyssRow row = report.getRows() == null ? null : report.getRows().stream()
                .filter(r -> r != null && target.equals(r.getUid()))
                .findFirst().orElse(null);
        if (row == null) throw new BusinessException("该成员不在本期战报中");
        row.setLeaveMark(normalized);
        reportMapper.updateById(report);
        log.info("战报 {} 出勤标记：UID={} mark={} operator={}", reportId, target,
                normalized == null ? "清除" : normalized, operator);
        return report;
    }

    /** 规则是否配置了自动触发（v2 按 triggerType，旧版按 trigger） */
    private static boolean isAutoRule(PointRule rule) {
        if (rule == null || rule.getOver() == null) return false;
        PointRule.OverRule o = rule.getOver();
        if (Integer.valueOf(2).equals(o.getSpecVersion())) {
            String t = o.getTriggerType() == null ? "" : o.getTriggerType();
            return !t.isBlank() && !"MANUAL_BATCH".equals(t) && !"MANUAL_MEMBER".equals(t);
        }
        return org.springframework.util.StringUtils.hasText(o.getTrigger());
    }

    /** 当月截至本次归属周五的战报；同一周五重复上传只保留最新一份，避免重复计入出勤/请假 */
    private List<AbyssReport> monthReports(String tenantId, YearMonth ym, LocalDate until) {
        Map<LocalDate, AbyssReport> byFriday = new LinkedHashMap<>();
        for (AbyssReport r : list(tenantId)) {
            LocalDate f = fridayOf(r);
            if (!YearMonth.from(f).equals(ym) || f.isAfter(until)) continue;
            byFriday.putIfAbsent(f, r); // list 已按归属周五倒序，首次即最新
        }
        return new ArrayList<>(byFriday.values());
    }

    /**
     * 战报上传后执行自动触发规则（统一引擎），返回追加到导入结果的摘要。
     * ON_UPLOAD：每次上传按优先级对每行命中；ON_MONTH_END：月末最后周五按出勤统计；
     * 请假扣分作为 ON_UPLOAD 的条件规则每次上传按当月累计判断。
     */
    private String runAutoTriggers(String tenantId, AbyssReport report, String operator) {
        RuleEngineService.RuleContext ctx = ruleEngine.buildContext(tenantId, "ON_UPLOAD", report, operator);
        RuleEngineService.ExecuteResult upload = ruleEngine.execute(tenantId, "ON_UPLOAD", ctx);
        RuleEngineService.ExecuteResult monthEnd = ruleEngine.execute(tenantId, "ON_MONTH_END", ctx);
        StringBuilder summary = new StringBuilder();
        if (upload != null && upload.getGrantedCount() > 0) summary.append(" / 上传自动规则 ").append(upload.getGrantedCount()).append(" 人次");
        if (monthEnd != null && monthEnd.getGrantedCount() > 0) summary.append(" / 月末自动规则 ").append(monthEnd.getGrantedCount()).append(" 人次");
        return summary.toString();
    }

    /** 是否已显式报备（请假 / 未请假） */
    private static boolean isMarked(String mark) {
        return "leave".equalsIgnoreCase(mark) || "unexcused".equalsIgnoreCase(mark);
    }

    /**
     * 单期出勤判定（月度预警 / 累计档案共用）：返回缺勤原因，null = 正常出席。
     * 未标记时沿用原口径：无该成员行 / absent / 无有效伤害 = 未参与；挑战次数低于 lowChallenge = 混三。
     * 家族管理显式标记的行（含未达标）强制计入，并按伤害线给出原因，供累计档案逐次明细展示。
     */
    private static String absenceReasonOf(AbyssReport.AbyssRow row, String mark, int lowChallenge, long damageFloor) {
        if (row == null) return "未参与";
        long damage = row.getDamage() == null ? 0L : row.getDamage();
        int challenges = row.getChallenges() == null ? 0 : row.getChallenges();
        if (Boolean.TRUE.equals(row.getAbsent()) || damage <= 0) return "未参与";
        if (challenges == 0) return "未参与"; // 与战报页「挑战=0 即未参与」的展示口径一致
        if (lowChallenge > 0 && challenges < lowChallenge) return "混三";
        if (isMarked(mark)) return damageFloor > 0 && damage < damageFloor ? "未达标" : "手动标记";
        return null;
    }

    /**
     * 成员管理页的出勤预警：按「请假自动扣分」规则同一口径统计本月请假次数。
     * 请假 = 未参与（当月战报无该成员 / 标记 absent / 无有效伤害）或混三（挑战次数 < lowChallenge）；
     * 家族管理在战报行显式标记请假 / 未请假的成员也计入（含未达标行），用于出勤预警展示拆分。
     * 同一归属周五重复上传只算一次；阈值取家族设置（已同步到规则的 missedTimes）。
     */
    public List<AttendanceWarning> attendanceWarnings(String tenantId) {
        AbyssReport latest = latest(tenantId);
        if (latest == null) return Collections.emptyList();
        LocalDate friday = fridayOf(latest);
        List<AbyssReport> monthReports = monthReports(tenantId, YearMonth.from(friday), friday);
        int totalSessions = monthReports.size();
        if (totalSessions == 0) return Collections.emptyList();

        PointRule.OverRule cfg = null;
        String ruleName = "请假自动扣分";
        List<PointRule> rules = ruleMapper.selectList(Wrappers.lambdaQuery(PointRule.class)
                .eq(PointRule::getTenantId, tenantId).eq(PointRule::getEnabled, true));
        for (PointRule rule : rules) {
            if (rule.getOver() != null && "monthEndAbsent".equalsIgnoreCase(rule.getOver().getTrigger())) {
                cfg = rule.getOver();
                ruleName = rule.getName();
                break;
            }
        }
        TenantConfig config = configMapper.selectById(tenantId);
        TenantConfig.Thresholds th = config == null || config.getThresholds() == null
                ? new TenantConfig.Thresholds() : config.getThresholds().filled();
        int threshold = th.getMonthlyLeaveLimit();
        int lowChallenge = th.getLowChallenge();
        int weeklyLimit = th.getWeeklyLeaveLimit();
        int dangerExtra = th.getDangerExtraLeaves();

        // 每期战报按 UID 去重保留原始行，缺勤判定统一交给 absenceReasonOf
        List<Map<String, AbyssReport.AbyssRow>> sessions = new ArrayList<>();
        for (AbyssReport r : monthReports) {
            Map<String, AbyssReport.AbyssRow> byUid = new HashMap<>();
            if (r.getRows() != null) {
                for (AbyssReport.AbyssRow row : r.getRows()) {
                    if (row == null || row.getUid() == null || row.getUid().isBlank()) continue;
                    byUid.putIfAbsent(row.getUid().trim(), row);
                }
            }
            sessions.add(byUid);
        }

        List<AttendanceWarning> result = new ArrayList<>();
        List<Member> members = memberMapper.selectList(
                Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId)).stream()
                .filter(AbyssService::isActive)
                .filter(m -> m.getAccount() != null && !m.getAccount().isBlank())
                .collect(java.util.stream.Collectors.toList());
        for (Member m : members) {
            String uid = m.getAccount().trim();
            AttendanceWarning w = new AttendanceWarning();
            w.setMemberId(m.getId());
            w.setUid(uid);
            w.setName(m.getNameDisplay());
            int leave = 0;
            int weeklyLeave = 0;
            for (Map<String, AbyssReport.AbyssRow> session : sessions) {
                AbyssReport.AbyssRow row = session.get(uid);
                String mark = row == null ? null : row.getLeaveMark();
                // 与累计档案共用同一判定：显式标记的未达标 / 其他行也计入，未标记仍按原口径
                if (absenceReasonOf(row, mark, lowChallenge, th.getDamageFloor()) == null) continue;
                if ("leave".equalsIgnoreCase(mark)) w.setApprovedLeaveCount(w.getApprovedLeaveCount() + 1);
                else if ("unexcused".equalsIgnoreCase(mark)) w.setUnexcusedLeaveCount(w.getUnexcusedLeaveCount() + 1);
                else w.setUnmarkedLeaveCount(w.getUnmarkedLeaveCount() + 1);
                leave++;
                weeklyLeave = 1;
            }
            w.setLeaveCount(leave);
            w.setTotalSessions(totalSessions);
            w.setThreshold(threshold);
            w.setRuleName(ruleName);
            w.setWeeklyLeaveCount(weeklyLeave);
            w.setWeeklyThreshold(weeklyLimit);
            boolean weeklyExceeded = weeklyLeave > weeklyLimit;
            w.setLevel(leave >= threshold + dangerExtra ? "danger"
                    : (leave >= threshold || weeklyExceeded) ? "warning" : "normal");
            result.add(w);
        }
        return result;
    }

    @Data
    public static class AttendanceWarning {
        private String memberId;
        private String uid;
        private String name;
        /** 本月请假次数（未参与 + 混三），仍含已标记请假的记录 */
        private int leaveCount;
        /** 其中：家族管理标记为「已请假」的缺勤次数 */
        private int approvedLeaveCount;
        /** 其中：标记为「未请假」的缺勤次数 */
        private int unexcusedLeaveCount;
        /** 其中：尚未标记的缺勤次数 */
        private int unmarkedLeaveCount;
        /** 本月已上传战报数 */
        private int totalSessions;
        /** 单周最多请假次数（月内各周最大值） */
        private int weeklyLeaveCount;
        /** 每周请假上限，0 = 不启用 */
        private int weeklyThreshold;
        /** 自动扣分阈值 */
        private int threshold;
        private String ruleName;
        /** normal / warning / danger */
        private String level;
    }

    /**
     * 成员累计出勤档案（只读）：按归属周五去重遍历系统内全部战报，逐期给出缺勤原因与报备标记。
     * 不参与扣分 / 预警等级计算；同日重复上传只按最新一期计一次。
     */
    public AttendanceHistory attendanceHistory(String tenantId, String memberId) {
        Member member = memberService.get(tenantId, memberId);
        if (member == null) throw new BusinessException("成员不存在或不属于当前家族");
        String uid = member.getAccount() == null ? "" : member.getAccount().trim();
        AttendanceHistory history = new AttendanceHistory();
        history.setMemberId(member.getId());
        history.setUid(uid);
        history.setName(member.getNameDisplay());

        TenantConfig config = configMapper.selectById(tenantId);
        TenantConfig.Thresholds th = config == null || config.getThresholds() == null
                ? new TenantConfig.Thresholds() : config.getThresholds().filled();
        int lowChallenge = th.getLowChallenge();
        long damageFloor = th.getDamageFloor();

        // 按归属周五去重：list 已按归属周五倒序，首次即最新；同时统计每月应有期数
        Map<LocalDate, AbyssReport> byFriday = new LinkedHashMap<>();
        for (AbyssReport r : list(tenantId)) byFriday.putIfAbsent(fridayOf(r), r);
        Map<String, Integer> sessionsByMonth = new LinkedHashMap<>();
        for (LocalDate friday : byFriday.keySet()) {
            sessionsByMonth.merge(YearMonth.from(friday).toString(), 1, Integer::sum);
        }
        List<LocalDate> fridays = new ArrayList<>(byFriday.keySet()); // 已倒序
        history.setSince(fridays.isEmpty() ? null : fridays.get(fridays.size() - 1).toString());
        AttendanceSummary summary = history.getSummary();
        summary.setTotalSessions(fridays.size());
        if (uid.isEmpty()) return history;

        Map<String, AttendanceMonth> monthMap = new LinkedHashMap<>();
        List<AttendanceRecord> records = new ArrayList<>();
        for (LocalDate friday : fridays) {
            AbyssReport report = byFriday.get(friday);
            AbyssReport.AbyssRow row = null;
            if (report.getRows() != null) {
                for (AbyssReport.AbyssRow candidate : report.getRows()) {
                    if (candidate == null || candidate.getUid() == null) continue;
                    if (uid.equals(candidate.getUid().trim())) { row = candidate; break; }
                }
            }
            String mark = row == null ? null : row.getLeaveMark();
            String reason = absenceReasonOf(row, mark, lowChallenge, damageFloor);
            if (reason == null) continue;

            String markKey = "leave".equalsIgnoreCase(mark) ? "leave"
                    : "unexcused".equalsIgnoreCase(mark) ? "unexcused" : "none";
            AttendanceRecord item = new AttendanceRecord();
            item.setReportId(report.getId());
            item.setFriday(friday.toString());
            item.setReason(reason);
            item.setMark(markKey);
            item.setChallenges(row == null ? 0 : (row.getChallenges() == null ? 0 : row.getChallenges()));
            item.setDamage(row == null ? 0L : (row.getDamage() == null ? 0L : row.getDamage()));
            records.add(item);

            summary.setAbsences(summary.getAbsences() + 1);
            if ("leave".equals(markKey)) summary.setApprovedLeave(summary.getApprovedLeave() + 1);
            else if ("unexcused".equals(markKey)) summary.setUnexcusedLeave(summary.getUnexcusedLeave() + 1);
            else summary.setUnmarkedLeave(summary.getUnmarkedLeave() + 1);

            String month = YearMonth.from(friday).toString();
            AttendanceMonth ms = monthMap.computeIfAbsent(month, key -> {
                AttendanceMonth m = new AttendanceMonth();
                m.setMonth(key);
                m.setTotalSessions(sessionsByMonth.getOrDefault(key, 0));
                return m;
            });
            ms.setAbsences(ms.getAbsences() + 1);
            if ("leave".equals(markKey)) ms.setApprovedLeave(ms.getApprovedLeave() + 1);
            else if ("unexcused".equals(markKey)) ms.setUnexcusedLeave(ms.getUnexcusedLeave() + 1);
            else ms.setUnmarkedLeave(ms.getUnmarkedLeave() + 1);
        }
        history.setRecords(records);
        history.setByMonth(new ArrayList<>(monthMap.values())); // 按首次出现顺序，即月份倒序
        return history;
    }

    @Data
    public static class AttendanceHistory {
        private String memberId;
        private String uid;
        private String name;
        /** 系统内最早战报归属周五，作为累计统计的数据起点 */
        private String since;
        private AttendanceSummary summary = new AttendanceSummary();
        /** 按月份倒序 */
        private List<AttendanceMonth> byMonth = new ArrayList<>();
        /** 按战报日期倒序 */
        private List<AttendanceRecord> records = new ArrayList<>();
    }

    @Data
    public static class AttendanceSummary {
        private int absences;
        private int approvedLeave;
        private int unexcusedLeave;
        private int unmarkedLeave;
        private int totalSessions;
    }

    @Data
    public static class AttendanceMonth {
        private String month;
        private int absences;
        private int totalSessions;
        private int approvedLeave;
        private int unexcusedLeave;
        private int unmarkedLeave;
    }

    @Data
    public static class AttendanceRecord {
        private String reportId;
        private String friday;
        /** 未参与 / 混三 / 未达标 / 手动标记 */
        private String reason;
        /** leave / unexcused / none */
        private String mark;
        private int challenges;
        private long damage;
    }

    /**
     * 同一战报日期重复上传：回滚该日期产生的全部自动积分与幂等标记。
     * 只处理 type=auto 且 auto_scope 精确匹配的流水，手动积分/申诉返还等不受影响。
     */
    private void rollbackAutoForDate(String tenantId, LocalDate reportDate) {
        String scope = autoScope(reportDate);
        List<PointLedger> old = ledgerMapper.selectList(Wrappers.lambdaQuery(PointLedger.class)
                .eq(PointLedger::getTenantId, tenantId)
                .eq(PointLedger::getType, "auto")
                .eq(PointLedger::getAutoScope, scope));
        if (old.isEmpty()) return;
        Map<String, Integer> deltaByMember = new HashMap<>();
        Set<String> keys = new HashSet<>();
        for (PointLedger entry : old) {
            deltaByMember.merge(entry.getMemberId(), entry.getAmount() == null ? 0 : entry.getAmount(), Integer::sum);
            if (entry.getAutoKey() != null && !entry.getAutoKey().isBlank()) keys.add(entry.getAutoKey());
        }
        for (Map.Entry<String, Integer> e : deltaByMember.entrySet()) {
            Member m = memberMapper.selectById(e.getKey());
            if (m == null || e.getValue() == 0) continue;
            m.setPoints((m.getPoints() == null ? 0 : m.getPoints()) - e.getValue());
            memberMapper.updateById(m);
        }
        ledgerMapper.deleteBatchIds(old.stream().map(PointLedger::getId).collect(java.util.stream.Collectors.toList()));
        if (!keys.isEmpty()) {
            settledMapper.delete(Wrappers.lambdaQuery(SettledWeek.class)
                    .eq(SettledWeek::getTenantId, tenantId)
                    .in(SettledWeek::getWeek, keys));
        }
        log.info("战报 {} 重复上传：回滚自动积分流水 {} 条，成员 {} 人", reportDate, old.size(), deltaByMember.size());
    }

    /** 自动触发幂等：写入 t_settled_week 的特殊键，已存在返回 false。键含成员 UID 时可能超 32 字符，用 MD5 摘要 */
    private boolean markAutoOnce(String tenantId, String key, String operator, int count) {
        String stored = key.length() > 32
                ? org.springframework.util.DigestUtils.md5DigestAsHex(key.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                : key;
        if (isWeekSettled(tenantId, stored)) return false;
        SettledWeek sw = new SettledWeek();
        sw.setId(idGen.next("SW"));
        sw.setTenantId(tenantId);
        sw.setWeek(stored);
        sw.setSettledAt(LocalDateTime.now());
        sw.setOperator(operator);
        sw.setGrantedCount(count);
        settledMapper.insert(sw);
        return true;
    }

    /** 自动触发发放：写流水并累加成员积分，记录幂等键与战报日期以支持覆盖回滚 */
    private void grantAuto(String tenantId, Member m, int points, String reason, String operator, String autoKey, String scope) {
        PointLedger ledger = new PointLedger();
        ledger.setId(idGen.next("L", 4));
        ledger.setTenantId(tenantId);
        ledger.setMemberId(m.getId());
        ledger.setTime(LocalDateTime.now());
        ledger.setAmount(points);
        ledger.setType("auto");
        ledger.setReason(reason);
        ledger.setOperator(operator == null || operator.isBlank()
                || "none".equalsIgnoreCase(operator.trim()) ? "系统" : operator.trim());
        ledger.setAutoKey(autoKey);
        ledger.setAutoScope(scope);
        ledgerMapper.insert(ledger);
        m.setPoints((m.getPoints() == null ? 0 : m.getPoints()) + points);
        memberMapper.updateById(m);
    }

    /** 兼容历史战报：UID 列可能是「昵称（UID）」整串，统一拆成纯 UID + 昵称 */
    private static void normalizeRow(AbyssReport.AbyssRow row) {
        if (row == null) return;
        String raw = row.getUid() == null ? "" : row.getUid().trim();
        if (raw.isEmpty()) return;
        String uid = raw;
        String inlineName = "";
        Matcher m = NAME_UID.matcher(raw);
        if (m.matches()) {
            uid = m.group(2);
            inlineName = m.group(1).trim();
        } else {
            Matcher digits = UID_DIGITS.matcher(raw);
            if (digits.find()) {
                uid = digits.group();
                inlineName = raw.replace(uid, "").replaceAll("[（()）\\s、,，]", "").trim();
            }
        }
        row.setUid(uid);
        if (!inlineName.isEmpty()) {
            String name = cleanName(inlineName);
            if (row.getName() == null || row.getName().isBlank() || row.getName().startsWith("战报成员")) {
                row.setName(name);
            }
            if (row.getNameDisplay() == null || row.getNameDisplay().isBlank() || row.getNameDisplay().startsWith("战报成员")) {
                row.setNameDisplay(name);
            }
        }
        row.setName(cleanName(row.getName()));
        row.setNameDisplay(cleanName(row.getNameDisplay()));
    }

    /** 剥离昵称里的组合符 / 藏文装饰块，避免前端显示方框 */
    private static String cleanName(String raw) {
        if (raw == null || raw.isEmpty()) return raw;
        StringBuilder sb = new StringBuilder();
        raw.codePoints().forEach(cp -> {
            int type = Character.getType(cp);
            if (type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK
                    || type == Character.ENCLOSING_MARK
                    || (cp >= 0x0F00 && cp <= 0x0FFF)
                    || (cp >= 0x20D0 && cp <= 0x20FF)) {
                return;
            }
            sb.appendCodePoint(cp);
        });
        return sb.toString().trim();
    }

    public static boolean isActive(Member m) {
        return m != null && !"left".equals(m.getStatus()) && !"removed".equals(m.getStatus())
                && !"inactive".equals(m.getAccountStatus());
    }

    public boolean isWeekSettled(String tenantId, String week) {
        return settledMapper.selectCount(Wrappers.lambdaQuery(SettledWeek.class)
                .eq(SettledWeek::getTenantId, tenantId).eq(SettledWeek::getWeek, week)) > 0;
    }

    @Data
    public static class SettleResult {
        private boolean ok;
        private List<String> issues = new ArrayList<>();
        private List<Grant> granted = new ArrayList<>();
        private List<PointLedger> ledger = new ArrayList<>();
        private int created;
        public void issue(String msg) { issues.add(msg); }
    }

    @Data
    public static class Grant {
        private String memberId;
        private String uid;
        private String name;
        private int points;
        private String ruleHit;
    }

    @Transactional
    public SettleResult settle(String tenantId, BizDtos.SettleReq req) {
        // 结算当前选中战报；未指定 reportId 时兼容旧逻辑取最近一期
        AbyssReport report;
        if (req.getReportId() != null && !req.getReportId().isBlank()) {
            report = reportMapper.selectById(req.getReportId());
            if (report == null || !tenantId.equals(report.getTenantId())) {
                SettleResult r = new SettleResult();
                r.issue("战报不存在或不属于当前家族");
                return r;
            }
            if (report.getRows() != null) report.getRows().forEach(AbyssService::normalizeRow);
        } else {
            report = latest(tenantId);
        }
        if (report == null || report.getRows() == null) {
            SettleResult r = new SettleResult();
            r.issue("暂无战报可结算");
            return r;
        }
        // 幂等周次以选中战报自身为准（每份战报独立周次），缺省回退请求周次
        String week = org.springframework.util.StringUtils.hasText(report.getWeek())
                ? report.getWeek() : req.getWeek();
        if (week == null || week.isBlank()) throw new BusinessException("周次不能为空");
        if (isWeekSettled(tenantId, week)) {
            SettleResult r = new SettleResult();
            r.issue("该周次已结算，不可重复结算");
            return r;
        }
        List<AbyssReport.AbyssRow> rows = report.getRows();
        SettleResult result = new SettleResult();

        // 校验：重复 UID
        Set<String> seen = new HashSet<>();
        for (AbyssReport.AbyssRow row : rows) {
            if (row.getUid() == null) continue;
            if (!seen.add(row.getUid())) result.issue("重复 UID " + row.getUid());
        }
        // 补建战报中出现但尚未建档的成员
        if (Boolean.TRUE.equals(req.getCreateMissing())) {
            result.setCreated(memberService.createMissingFromReport(tenantId, rows));
        }

        // 手动结算规则：由统一引擎求值（自动规则在上传时已处理，此处不重复命中）
        List<PointRule> rules = ruleEngine.rulesFor(tenantId, "MANUAL_BATCH");
        RuleEngineService.RuleContext ctx = ruleEngine.buildContext(tenantId, "MANUAL_BATCH", report, req.getOperator());

        for (AbyssReport.AbyssRow row : rows) {
            if (Boolean.TRUE.equals(row.getAbsent())) continue;
            if (row.getUid() == null || row.getUid().isBlank()) continue; // 无 UID 的行不参与结算
            Member m = memberService.findByAccount(tenantId, row.getUid());
            if (m == null) { result.issue("成员档案不存在，UID " + row.getUid()); continue; }

            RuleEngineService.Subject subject = RuleEngineService.Subject.of(
                    m, row, ctx.getMonthlyStats().get(row.getUid() == null ? "" : row.getUid().trim()));
            int award = 0;
            String hit = "";
            for (PointRule rule : rules) {
                Integer pts = ruleEngine.evaluate(rule, subject, ctx);
                if (pts != null && pts != 0) { award = pts; hit = rule.getName(); break; }
            }
            if (award == 0) continue;

            PointLedger ledger = new PointLedger();
            ledger.setId(idGen.next("L", 4));
            ledger.setTenantId(tenantId);
            ledger.setMemberId(m.getId());
            ledger.setTime(LocalDateTime.now());
            ledger.setAmount(award);
            ledger.setType("rule");
            ledger.setReason("深渊结算 " + week + "（" + hit + "）");
            ledger.setOperator(req.getOperator() == null ? "系统" : req.getOperator());
            ledgerMapper.insert(ledger);
            result.getLedger().add(ledger);

            m.setPoints((m.getPoints() == null ? 0 : m.getPoints()) + award);
            memberMapper.updateById(m);

            Grant g = new Grant();
            g.setMemberId(m.getId());
            g.setUid(row.getUid());
            g.setName(m.getNameDisplay());
            g.setPoints(award);
            g.setRuleHit(hit);
            result.getGranted().add(g);
        }

        SettledWeek sw = new SettledWeek();
        sw.setId(idGen.next("SW"));
        sw.setTenantId(tenantId);
        sw.setWeek(week);
        sw.setSettledAt(LocalDateTime.now());
        sw.setOperator(req.getOperator());
        sw.setGrantedCount(result.getGranted().size());
        settledMapper.insert(sw);
        result.setOk(true);
        return result;
    }

}
