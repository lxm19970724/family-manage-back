package com.ninja.family.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ninja.family.entity.AbyssReport;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.PointLedger;
import com.ninja.family.entity.PointRule;
import com.ninja.family.entity.SettledWeek;
import com.ninja.family.entity.TenantConfig;
import com.ninja.family.mapper.AbyssReportMapper;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.PointLedgerMapper;
import com.ninja.family.mapper.PointRuleMapper;
import com.ninja.family.mapper.SettledWeekMapper;
import com.ninja.family.mapper.TenantConfigMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 统一积分规则引擎。
 * 一条规则 = 触发类型 + 作用范围 + 条件组 + 执行动作；v2 规则存于 over_json（specVersion=2），无需 DDL。
 * 旧版规则（specVersion 为空）按原 trigger 语义等价转换后由同一引擎执行。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuleEngineService {
    private final PointRuleMapper ruleMapper;
    private final PointLedgerMapper ledgerMapper;
    private final MemberMapper memberMapper;
    private final AbyssReportMapper reportMapper;
    private final SettledWeekMapper settledMapper;
    private final TenantConfigMapper configMapper;
    private final IdGenerator idGen;

    // ==================== 上下文 ====================

    /** 规则执行上下文：一次触发（上传/结算/试算）共用的战报、月份统计与候选对象 */
    @Data
    public static class RuleContext {
        private String tenantId;
        private String triggerType;
        private AbyssReport report;
        private LocalDate friday;
        private String scope;
        private YearMonth month;
        private String operator;
        private int lowChallenge;
        private long qualifiedFloor;
        /** 家族统一阈值：规则未显式配置时的兜底值 */
        private TenantConfig.Thresholds thresholds = new TenantConfig.Thresholds();
        private Map<String, MonthlyStat> monthlyStats = new HashMap<>();
        private List<Subject> subjects = new ArrayList<>();
    }

    /** 成员在某月的出勤统计 */
    @Data
    public static class MonthlyStat {
        private int sessions;
        private int present;
        private int leave;
        private int qualified;
        private long damage;
    }

    /** 规则求值对象：成员 + 可选战报行 + 派生指标 */
    @Data
    public static class Subject {
        private Member member;
        private AbyssReport.AbyssRow row;
        private String uid;
        private int rank;
        private long damage;
        private int challenges;
        private int attendanceMonth;
        private int leaveMonth;
        private int qualifiedMonth;

        public static Subject of(Member m, AbyssReport.AbyssRow row, MonthlyStat stat) {
            Subject s = new Subject();
            s.setMember(m);
            s.setRow(row);
            s.setUid(m.getAccount() == null ? "" : m.getAccount().trim());
            s.setRank(row == null || row.getRank() == null ? 999 : row.getRank());
            s.setDamage(row == null || row.getDamage() == null ? 0 : row.getDamage());
            s.setChallenges(row == null || row.getChallenges() == null ? 0 : row.getChallenges());
            MonthlyStat st = stat == null ? new MonthlyStat() : stat;
            s.setAttendanceMonth(st.getPresent());
            s.setLeaveMonth(st.getLeave());
            s.setQualifiedMonth(st.getQualified());
            return s;
        }
    }

    /** 从战报构建上下文：解析归属日期、汇总当月出勤/请假/达标 */
    public RuleContext buildContext(String tenantId, String triggerType, AbyssReport report, String operator) {
        RuleContext ctx = new RuleContext();
        ctx.setTenantId(tenantId);
        ctx.setTriggerType(triggerType);
        ctx.setReport(report);
        LocalDate friday = report == null ? LocalDate.now() : AbyssService.fridayOf(report);
        ctx.setFriday(friday);
        ctx.setScope("RPT|" + (report == null ? friday : AbyssService.dateOf(report)));
        ctx.setMonth(YearMonth.from(friday));
        // 战报上传人的 Excel 字段可能为空或字面量 "none"，不作为操作人展示，统一归为「系统」
        String normalizedOperator = (operator == null || operator.isBlank()
                || "none".equalsIgnoreCase(operator.trim())) ? "系统" : operator.trim();
        ctx.setOperator(normalizedOperator);

        TenantConfig familyConfig = configMapper.selectById(tenantId);
        TenantConfig.Thresholds th = familyConfig == null || familyConfig.getThresholds() == null
                ? new TenantConfig.Thresholds() : familyConfig.getThresholds().filled();
        ctx.setThresholds(th);

        List<PointRule> enabled = enabledRules(tenantId);
        ctx.setLowChallenge(enabled.stream()
                .map(PointRule::getOver)
                .filter(Objects::nonNull)
                .map(PointRule.OverRule::getLowChallenge)
                .filter(v -> v != null && v > 0)
                .findFirst().orElse(th.getLowChallenge()));
        ctx.setQualifiedFloor(enabled.stream()
                .map(PointRule::getOver)
                .filter(Objects::nonNull)
                .map(o -> o.getQualifiedFloor() != null ? o.getQualifiedFloor() : o.getDamageFloor())
                .filter(v -> v != null && v > 0)
                .findFirst().orElse(th.getDamageFloor()));

        List<AbyssReport> monthReports = monthReports(tenantId, ctx.getMonth(), friday);
        Map<String, MonthlyStat> stats = monthlyStats(monthReports, ctx.getLowChallenge(), ctx.getQualifiedFloor());
        ctx.setMonthlyStats(stats);

        List<Subject> subjects = new ArrayList<>();
        Map<String, Member> members = activeMembers(tenantId).stream()
                .filter(m -> m.getAccount() != null && !m.getAccount().isBlank())
                .collect(Collectors.toMap(m -> m.getAccount().trim(), m -> m, (a, b) -> a, LinkedHashMap::new));
        if (report != null && report.getRows() != null) {
            for (AbyssReport.AbyssRow row : report.getRows()) {
                if (row == null || row.getUid() == null || row.getUid().isBlank()) continue;
                if (Boolean.TRUE.equals(row.getAbsent())) continue;
                Member m = members.get(row.getUid().trim());
                if (m == null) continue;
                subjects.add(Subject.of(m, row, stats.get(row.getUid().trim())));
            }
        }
        for (Map.Entry<String, Member> e : members.entrySet()) {
            if (subjects.stream().anyMatch(s -> s.getUid().equals(e.getKey()))) continue;
            subjects.add(Subject.of(e.getValue(), null, stats.get(e.getKey())));
        }
        ctx.setSubjects(subjects);
        return ctx;
    }

    private List<PointRule> enabledRules(String tenantId) {
        return ruleMapper.selectList(Wrappers.lambdaQuery(PointRule.class)
                .eq(PointRule::getTenantId, tenantId).eq(PointRule::getEnabled, true));
    }

    private Map<String, Member> activeMemberMap(String tenantId) {
        return activeMembers(tenantId).stream()
                .filter(m -> m.getAccount() != null && !m.getAccount().isBlank())
                .collect(Collectors.toMap(m -> m.getAccount().trim(), m -> m, (a, b) -> a, LinkedHashMap::new));
    }

    private List<Member> activeMembers(String tenantId) {
        return memberMapper.selectList(Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId))
                .stream().filter(AbyssService::isActive).collect(Collectors.toList());
    }

    private List<AbyssReport> monthReports(String tenantId, YearMonth ym, LocalDate until) {
        Map<LocalDate, AbyssReport> byFriday = new LinkedHashMap<>();
        List<AbyssReport> all = reportMapper.selectList(Wrappers.lambdaQuery(AbyssReport.class)
                .eq(AbyssReport::getTenantId, tenantId));
        all.sort(Comparator.comparing(AbyssService::fridayOf).reversed()
                .thenComparing(AbyssReport::getUploadedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        for (AbyssReport r : all) {
            LocalDate f = AbyssService.fridayOf(r);
            if (!YearMonth.from(f).equals(ym) || f.isAfter(until)) continue;
            byFriday.putIfAbsent(f, r);
        }
        return new ArrayList<>(byFriday.values());
    }

    private Map<String, MonthlyStat> monthlyStats(List<AbyssReport> reports, int lowChallenge, long qualifiedFloor) {
        Map<String, MonthlyStat> stats = new HashMap<>();
        for (AbyssReport r : reports) {
            MonthlyStat session = new MonthlyStat();
            if (r.getRows() != null) {
                for (AbyssReport.AbyssRow row : r.getRows()) {
                    if (row == null || row.getUid() == null || row.getUid().isBlank()) continue;
                    String uid = row.getUid().trim();
                    MonthlyStat st = stats.computeIfAbsent(uid, k -> new MonthlyStat());
                    st.setSessions(st.getSessions() + 1);
                    if (Boolean.TRUE.equals(row.getAbsent()) || row.getDamage() == null || row.getDamage() <= 0) {
                        st.setLeave(st.getLeave() + 1);
                        continue;
                    }
                    st.setPresent(st.getPresent() + 1);
                    st.setDamage(st.getDamage() + row.getDamage());
                    if (qualifiedFloor > 0 && row.getDamage() >= qualifiedFloor) st.setQualified(st.getQualified() + 1);
                    if (lowChallenge > 0 && (row.getChallenges() == null || row.getChallenges() < lowChallenge)) {
                        st.setLeave(st.getLeave() + 1);
                    }
                }
            }
        }
        return stats;
    }

    // ==================== 求值 ====================

    /** 单条规则对单个对象的求值：返回分值（含负数），null = 不命中 */
    public Integer evaluate(PointRule rule, Subject subject, RuleContext ctx) {
        if (rule == null || subject == null) return null;
        PointRule.OverRule spec = rule.getOver();
        if (spec == null || !Integer.valueOf(2).equals(spec.getSpecVersion())) {
            return evaluateLegacy(rule, subject, ctx);
        }
        if (!inValidPeriod(spec, ctx == null || ctx.getFriday() == null ? LocalDate.now() : ctx.getFriday())) return null;
        if (!matchConditions(spec, subject)) return null;
        return resolveAction(spec.getAction(), subject);
    }

    private boolean inValidPeriod(PointRule.OverRule spec, LocalDate date) {
        if (spec.getValidFrom() != null && !spec.getValidFrom().isBlank() && date.isBefore(LocalDate.parse(spec.getValidFrom()))) return false;
        return !(spec.getValidUntil() != null && !spec.getValidUntil().isBlank() && date.isAfter(LocalDate.parse(spec.getValidUntil())));
    }

    private boolean matchConditions(PointRule.OverRule spec, Subject s) {
        if (spec.getConditions() == null || spec.getConditions().isEmpty()) return true;
        boolean any = "OR".equalsIgnoreCase(spec.getConditionJoin());
        for (PointRule.OverRule.Condition c : spec.getConditions()) {
            boolean hit = matchCondition(c, s);
            if (any && hit) return true;
            if (!any && !hit) return false;
        }
        return !any;
    }

    private boolean matchCondition(PointRule.OverRule.Condition c, Subject s) {
        if (c == null || c.getField() == null) return false;
        BigDecimal actual = fieldValue(c.getField(), s);
        if (actual == null) return false;
        String op = c.getOp() == null ? "gte" : c.getOp().toLowerCase(Locale.ROOT);
        BigDecimal v = num(c.getValue());
        switch (op) {
            case "gte": return v != null && actual.compareTo(v) >= 0;
            case "lte": return v != null && actual.compareTo(v) <= 0;
            case "gt": return v != null && actual.compareTo(v) > 0;
            case "lt": return v != null && actual.compareTo(v) < 0;
            case "eq": return v != null && actual.compareTo(v) == 0;
            case "ne": return v != null && actual.compareTo(v) != 0;
            case "between": {
                BigDecimal v2 = num(c.getValue2());
                return v != null && v2 != null && actual.compareTo(v) >= 0 && actual.compareTo(v2) <= 0;
            }
            case "in": {
                if (!(c.getValue() instanceof List)) return false;
                return ((List<?>) c.getValue()).stream().map(RuleEngineService::num).filter(Objects::nonNull)
                        .anyMatch(x -> x.compareTo(actual) == 0);
            }
            default: return false;
        }
    }

    private BigDecimal fieldValue(String field, Subject s) {
        Member m = s.getMember();
        switch (field) {
            case "rank": return BigDecimal.valueOf(s.getRank());
            case "damage": return BigDecimal.valueOf(s.getDamage());
            case "challenges": return BigDecimal.valueOf(s.getChallenges());
            case "attendanceMonth": return BigDecimal.valueOf(s.getAttendanceMonth());
            case "leaveMonth": return BigDecimal.valueOf(s.getLeaveMonth());
            case "qualifiedMonth": return BigDecimal.valueOf(s.getQualifiedMonth());
            case "points": return BigDecimal.valueOf(m.getPoints() == null ? 0 : m.getPoints());
            case "role": case "title": {
                String t = m.getTitle();
                return t == null ? null : BigDecimal.valueOf(t.hashCode());
            }
            case "status": {
                String st = m.getStatus();
                return st == null ? null : BigDecimal.valueOf(st.hashCode());
            }
            default: return null;
        }
    }

    private Integer resolveAction(PointRule.OverRule.Action action, Subject s) {
        if (action == null) return null;
        Integer pts = null;
        String mode = action.getMode() == null ? "FIXED" : action.getMode().toUpperCase(Locale.ROOT);
        if ("TIER".equals(mode) && action.getTiers() != null) {
            for (PointRule.Tier tier : action.getTiers()) {
                if (s.getRank() >= tier.getFrom() && s.getRank() <= tier.getTo()) { pts = tier.getPoints(); break; }
            }
        } else if ("FORMULA".equals(mode) && action.getFormula() != null) {
            pts = evalFormula(action.getFormula(), s);
        } else {
            pts = action.getPoints() == null ? rulePointsFallback(action) : action.getPoints();
        }
        if (pts == null || pts == 0) return null;
        if (action.getCap() != null && action.getCap() > 0 && Math.abs(pts) > action.getCap()) {
            pts = action.getCap() * (pts < 0 ? -1 : 1);
        }
        return pts;
    }

    private Integer rulePointsFallback(PointRule.OverRule.Action action) {
        return action.getPoints();
    }

    /** 旧版规则等价转换：把 tiers / threshold / monthEnd / monthEndAbsent 映射成 v2 求值 */
    private Integer evaluateLegacy(PointRule rule, Subject s, RuleContext ctx) {
        PointRule.OverRule o = rule.getOver();
        String trigger = o == null || o.getTrigger() == null ? "" : o.getTrigger().toLowerCase(Locale.ROOT);
        if ("upload".equals(trigger)) {
            if (rule.getTiers() != null) {
                for (PointRule.Tier tier : rule.getTiers()) {
                    if (s.getRank() >= tier.getFrom() && s.getRank() <= tier.getTo()) return tier.getPoints();
                }
            }
            if (rule.getThreshold() != null && s.getRow() != null && s.getRow().getDamage() != null) {
                long dmg = s.getRow().getDamage();
                boolean below = Boolean.TRUE.equals(o.getDamageBelow());
                if (below ? dmg < rule.getThreshold() : dmg >= rule.getThreshold()) return rule.getPoints();
            }
            return null;
        }
        if ("monthend".equals(trigger)) {
            if (ctx.getFriday() == null || !ctx.getFriday().equals(lastFridayOfMonth(ctx.getFriday()))) return null;
            long floor = o.getDamageFloor() == null ? ctx.getThresholds().getDamageFloor() : o.getDamageFloor();
            int required = o.getQualifiedTimes() == null || o.getQualifiedTimes() < 1
                    ? ctx.getThresholds().getQualifiedTimes() : o.getQualifiedTimes();
            // 达标次数按当月全部战报统计，需要重新计算（上下文只统计出勤）
            int qualified = qualifiedCount(ctx.getTenantId(), ctx.getMonth(), ctx.getFriday(), s.getUid(), floor);
            return qualified >= required ? o.getBonus() : null;
        }
        if ("monthendabsent".equals(trigger)) {
            int threshold = o.getMissedTimes() == null || o.getMissedTimes() < 1
                    ? ctx.getThresholds().getMonthlyLeaveLimit() : o.getMissedTimes();
            int penalty = Math.abs(o.getMissedPenalty() == null ? 0 : o.getMissedPenalty());
            return penalty > 0 && s.getLeaveMonth() >= threshold ? -penalty : null;
        }
        // 无 trigger = 旧版手动结算规则：超越奖励 > 名次区间 > 伤害类型固定分
        if (trigger.isEmpty()) {
            if (o != null && s.getRank() > o.getRank() && s.getChallenges() >= o.getMinChallenges()) return o.getPoints();
            if (rule.getTiers() != null) {
                for (PointRule.Tier tier : rule.getTiers()) {
                    if (s.getRank() >= tier.getFrom() && s.getRank() <= tier.getTo()) return tier.getPoints();
                }
            }
            if ("damage".equals(rule.getType())) return rule.getPoints();
        }
        return null;
    }

    private int qualifiedCount(String tenantId, YearMonth ym, LocalDate until, String uid, long floor) {
        int count = 0;
        for (AbyssReport r : monthReports(tenantId, ym, until)) {
            if (r.getRows() == null) continue;
            for (AbyssReport.AbyssRow row : r.getRows()) {
                if (row == null || row.getUid() == null || !uid.equals(row.getUid().trim())) continue;
                if (Boolean.TRUE.equals(row.getAbsent())) continue;
                if (row.getDamage() != null && row.getDamage() >= floor) { count++; break; }
            }
        }
        return count;
    }

    private static LocalDate lastFridayOfMonth(LocalDate d) {
        YearMonth ym = YearMonth.from(d);
        LocalDate last = ym.atEndOfMonth();
        return last.minusDays((last.getDayOfWeek().getValue() - 5 + 7) % 7);
    }

    /** 极简四则公式求值，仅允许字段名、数字与 + - * / ( )，不使用脚本引擎 */
    private Integer evalFormula(String formula, Subject s) {
        try {
            String expr = formula.replaceAll("\\s+", "");
            expr = expr.replace("damage", String.valueOf(s.getDamage()))
                    .replace("rank", String.valueOf(s.getRank()))
                    .replace("challenges", String.valueOf(s.getChallenges()))
                    .replace("attendanceMonth", String.valueOf(s.getAttendanceMonth()))
                    .replace("leaveMonth", String.valueOf(s.getLeaveMonth()))
                    .replace("qualifiedMonth", String.valueOf(s.getQualifiedMonth()))
                    .replace("points", String.valueOf(s.getMember().getPoints() == null ? 0 : s.getMember().getPoints()));
            if (!expr.matches("[0-9+\\-*/().]+")) return null;
            return new BigDecimal(calc(expr)).intValue();
        } catch (Exception e) {
            log.warn("公式求值失败: {} -> {}", formula, e.getMessage());
            return null;
        }
    }

    private double calc(String expr) {
        List<String> tokens = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < expr.length(); i++) {
            char ch = expr.charAt(i);
            if ("+-*/()".indexOf(ch) >= 0) {
                if (sb.length() > 0) { tokens.add(sb.toString()); sb.setLength(0); }
                tokens.add(String.valueOf(ch));
            } else sb.append(ch);
        }
        if (sb.length() > 0) tokens.add(sb.toString());
        int[] pos = {0};
        return parseExpr(tokens, pos);
    }

    private double parseExpr(List<String> t, int[] p) {
        double v = parseTerm(t, p);
        while (p[0] < t.size() && (t.get(p[0]).equals("+") || t.get(p[0]).equals("-"))) {
            String op = t.get(p[0]++);
            double r = parseTerm(t, p);
            v = op.equals("+") ? v + r : v - r;
        }
        return v;
    }

    private double parseTerm(List<String> t, int[] p) {
        double v = parseFactor(t, p);
        while (p[0] < t.size() && (t.get(p[0]).equals("*") || t.get(p[0]).equals("/"))) {
            String op = t.get(p[0]++);
            double r = parseFactor(t, p);
            v = op.equals("*") ? v * r : (r == 0 ? 0 : v / r);
        }
        return v;
    }

    private double parseFactor(List<String> t, int[] p) {
        if (p[0] >= t.size()) return 0;
        String token = t.get(p[0]++);
        if (token.equals("(")) {
            double v = parseExpr(t, p);
            if (p[0] < t.size() && t.get(p[0]).equals(")")) p[0]++;
            return v;
        }
        if (token.equals("-") && p[0] < t.size()) return -parseFactor(t, p);
        try { return Double.parseDouble(token); } catch (Exception e) { return 0; }
    }

    private static BigDecimal num(Object v) {
        if (v == null) return null;
        try { return new BigDecimal(String.valueOf(v)); } catch (Exception e) { return null; }
    }

    // ==================== 执行与试算 ====================

    /** 按触发类型取规则，按优先级降序（大者先命中） */
    public List<PointRule> rulesFor(String tenantId, String triggerType) {
        return enabledRules(tenantId).stream()
                .filter(r -> triggerMatches(r, triggerType))
                .sorted(Comparator.comparingInt((PointRule r) -> r.getPriority() == null ? 0 : r.getPriority()).reversed())
                .collect(Collectors.toList());
    }

    private boolean triggerMatches(PointRule rule, String triggerType) {
        PointRule.OverRule o = rule.getOver();
        if (o == null) return false;
        if (Integer.valueOf(2).equals(o.getSpecVersion())) {
            return triggerType != null && triggerType.equalsIgnoreCase(o.getTriggerType());
        }
        String legacy = o.getTrigger() == null ? "" : o.getTrigger().toLowerCase(Locale.ROOT);
        if ("ON_UPLOAD".equalsIgnoreCase(triggerType)) return "upload".equals(legacy) || "monthendabsent".equals(legacy);
        if ("ON_MONTH_END".equalsIgnoreCase(triggerType)) return "monthend".equals(legacy);
        if ("MANUAL_BATCH".equalsIgnoreCase(triggerType)) return legacy.isEmpty();
        return false;
    }

    /** 作用范围过滤 */
    private boolean inScope(PointRule rule, Subject subject) {
        PointRule.OverRule o = rule.getOver();
        if (o == null || o.getScope() == null || o.getScope().isBlank() || "ABYSS_ROW".equals(o.getScope())) {
            return subject.getRow() != null;
        }
        if ("ALL_MEMBERS".equals(o.getScope())) return true;
        if ("SPECIFIED_MEMBERS".equals(o.getScope())) {
            return o.getMemberIds() != null && o.getMemberIds().contains(subject.getUid());
        }
        return subject.getRow() != null;
    }

    /** 试算：返回每条规则的命中明细，不写任何数据 */
    public DryRunResult dryRun(String tenantId, String ruleId, RuleContext ctx) {
        PointRule rule = ruleMapper.selectById(ruleId);
        DryRunResult result = new DryRunResult();
        if (rule == null || !tenantId.equals(rule.getTenantId())) return result;
        result.setRuleId(ruleId);
        result.setRuleName(rule.getName());
        for (Subject s : ctx.getSubjects()) {
            if (!inScope(rule, s)) continue;
            Integer pts = evaluate(rule, s, ctx);
            if (pts == null || pts == 0) continue;
            Hit hit = new Hit();
            hit.setUid(s.getUid());
            hit.setName(s.getMember().getNameDisplay());
            hit.setRank(s.getRank());
            hit.setPoints(pts);
            result.getHits().add(hit);
            result.setTotalPoints(result.getTotalPoints() + pts);
        }
        return result;
    }

    /** 执行：按触发类型遍历规则，命中即发放（同优先级命中第一条后停止该对象） */
    @Transactional
    public ExecuteResult execute(String tenantId, String triggerType, RuleContext ctx) {
        ExecuteResult result = new ExecuteResult();
        List<PointRule> rules = rulesFor(tenantId, triggerType);
        if (rules.isEmpty()) return result;

        Map<String, Member> members = activeMemberMap(tenantId);
        boolean batchManual = "MANUAL_BATCH".equalsIgnoreCase(triggerType);
        boolean monthEnd = "ON_MONTH_END".equalsIgnoreCase(triggerType);

        for (Subject s : ctx.getSubjects()) {
            Member m = members.get(s.getUid());
            if (m == null) continue;
            for (PointRule rule : rules) {
                if (!inScope(rule, s)) continue;
                if (monthEnd && !isLastFriday(ctx.getFriday())) continue;
                Integer pts = evaluate(rule, s, ctx);
                if (pts == null || pts == 0) continue;
                String key = idemKey(rule, s, ctx, batchManual);
                if (key != null && !markOnce(tenantId, key, ctx.getOperator(), 1)) continue;
                grant(tenantId, m, pts, rule, ctx, key);
                Grant g = new Grant();
                g.setUid(s.getUid());
                g.setName(m.getNameDisplay());
                g.setPoints(pts);
                g.setRuleId(rule.getId());
                g.setRuleName(rule.getName());
                result.getGrants().add(g);
                result.setTotalPoints(result.getTotalPoints() + pts);
                break;
            }
        }
        result.setGrantedCount(result.getGrants().size());
        return result;
    }

    private boolean isLastFriday(LocalDate d) {
        return d != null && d.equals(lastFridayOfMonth(d));
    }

    private String idemKey(PointRule rule, Subject s, RuleContext ctx, boolean batchManual) {
        PointRule.OverRule o = rule.getOver();
        String idem = o == null || o.getIdempotency() == null ? "" : o.getIdempotency().toUpperCase(Locale.ROOT);
        if (batchManual || "NONE".equals(idem)) return null;
        if (o != null && Integer.valueOf(2).equals(o.getSpecVersion())) {
            if ("PER_MONTH".equals(idem)) return "AUTO-M|" + ctx.getMonth() + "|" + rule.getId() + "|" + s.getUid();
            return "AUTO-U|" + ctx.getFriday() + "|" + rule.getId() + "|" + s.getUid();
        }
        String legacy = o == null || o.getTrigger() == null ? "" : o.getTrigger().toLowerCase(Locale.ROOT);
        if ("monthend".equals(legacy)) return "AUTO-ME|" + ctx.getFriday() + "|" + rule.getId() + "|" + s.getUid();
        if ("monthendabsent".equals(legacy)) return "AUTO-MA|" + ctx.getMonth() + "|" + rule.getId() + "|" + s.getUid();
        return "AUTO-U|" + ctx.getFriday() + "|" + rule.getId() + "|" + s.getUid();
    }

    private boolean markOnce(String tenantId, String key, String operator, int count) {
        String stored = key.length() > 32
                ? org.springframework.util.DigestUtils.md5DigestAsHex(key.getBytes(java.nio.charset.StandardCharsets.UTF_8)) : key;
        if (settledMapper.selectCount(Wrappers.lambdaQuery(SettledWeek.class)
                .eq(SettledWeek::getTenantId, tenantId).eq(SettledWeek::getWeek, stored)) > 0) return false;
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

    private void grant(String tenantId, Member m, int pts, PointRule rule, RuleContext ctx, String autoKey) {
        PointLedger ledger = new PointLedger();
        ledger.setId(idGen.next("L", 4));
        ledger.setTenantId(tenantId);
        ledger.setMemberId(m.getId());
        ledger.setTime(LocalDateTime.now());
        ledger.setAmount(pts);
        ledger.setType(autoKey == null ? "rule" : "auto");
        ledger.setReason("自动触发·" + rule.getName());
        ledger.setOperator(ctx.getOperator());
        ledger.setAutoKey(autoKey == null ? "MAN|" + rule.getId() + "|" + m.getAccount() : autoKey);
        ledger.setAutoScope(ctx.getScope());
        ledgerMapper.insert(ledger);
        m.setPoints((m.getPoints() == null ? 0 : m.getPoints()) + pts);
        memberMapper.updateById(m);
    }

    /** 回滚某 scope 的自动积分（同日战报覆盖时调用），只处理 type=auto 且 auto_scope 精确匹配 */
    @Transactional
    public int rollback(String tenantId, String scope) {
        List<PointLedger> old = ledgerMapper.selectList(Wrappers.lambdaQuery(PointLedger.class)
                .eq(PointLedger::getTenantId, tenantId)
                .eq(PointLedger::getType, "auto")
                .eq(PointLedger::getAutoScope, scope));
        if (old.isEmpty()) return 0;
        Map<String, Integer> delta = new HashMap<>();
        Set<String> keys = new HashSet<>();
        for (PointLedger e : old) {
            delta.merge(e.getMemberId(), e.getAmount() == null ? 0 : e.getAmount(), Integer::sum);
            if (e.getAutoKey() != null && !e.getAutoKey().isBlank()) keys.add(e.getAutoKey());
        }
        for (Map.Entry<String, Integer> e : delta.entrySet()) {
            Member m = memberMapper.selectById(e.getKey());
            if (m == null || e.getValue() == 0) continue;
            m.setPoints((m.getPoints() == null ? 0 : m.getPoints()) - e.getValue());
            memberMapper.updateById(m);
        }
        ledgerMapper.deleteBatchIds(old.stream().map(PointLedger::getId).collect(Collectors.toList()));
        if (!keys.isEmpty()) {
            settledMapper.delete(Wrappers.lambdaQuery(SettledWeek.class)
                    .eq(SettledWeek::getTenantId, tenantId).in(SettledWeek::getWeek, keys));
        }
        log.info("回滚规则自动积分 scope={} 流水={} 条", scope, old.size());
        return old.size();
    }

    // ==================== 结果对象 ====================

    @Data
    public static class DryRunResult {
        private String ruleId;
        private String ruleName;
        private int totalPoints;
        private List<Hit> hits = new ArrayList<>();
    }

    @Data
    public static class Hit {
        private String uid;
        private String name;
        private int rank;
        private int points;
    }

    @Data
    public static class ExecuteResult {
        private int grantedCount;
        private int totalPoints;
        private List<Grant> grants = new ArrayList<>();
    }

    @Data
    public static class Grant {
        private String uid;
        private String name;
        private int points;
        private String ruleId;
        private String ruleName;
    }
}
