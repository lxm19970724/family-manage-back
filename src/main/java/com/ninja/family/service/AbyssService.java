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

    private final AbyssReportMapper reportMapper;
    private final SettledWeekMapper settledMapper;
    private final PointRuleMapper ruleMapper;
    private final PointLedgerMapper ledgerMapper;
    private final MemberMapper memberMapper;
    private final MemberService memberService;
    private final IdGenerator idGen;

    /**
     * 深渊挑战固定每周五进行：一份战报归属其「战报日期」所在周最近的周五（含当天/之前）。
     * 战报日期取 date（Excel 内战报日期，缺省为上传日）。
     */
    private static LocalDate fridayOf(AbyssReport report) {
        LocalDate base;
        try {
            base = LocalDate.parse(report.getDate().substring(0, 10));
        } catch (Exception e) {
            base = report.getUploadedAt() == null ? LocalDate.now() : report.getUploadedAt().toLocalDate();
        }
        int daysBack = (base.getDayOfWeek().getValue() - 5 + 7) % 7;
        return base.minusDays(daysBack);
    }

    /** 当前日期之前（含当天）最近的一个周五 */
    private static LocalDate currentFriday() {
        LocalDate today = LocalDate.now();
        return today.minusDays((today.getDayOfWeek().getValue() - 5 + 7) % 7);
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
        String week = org.springframework.util.StringUtils.hasText(req.getWeek()) ? req.getWeek().trim() : "未命名周次";
        AbyssReport report = new AbyssReport();
        report.setId(idGen.next("AR"));
        report.setTenantId(tenantId);
        report.setTitle(org.springframework.util.StringUtils.hasText(req.getTitle()) ? req.getTitle().trim() : "深渊战报 · " + week);
        report.setWeek(week);
        report.setDate(org.springframework.util.StringUtils.hasText(req.getDate()) ? req.getDate().trim() : java.time.LocalDate.now().toString());
        report.setFile(org.springframework.util.StringUtils.hasText(req.getFile()) ? req.getFile().trim() : "深渊挑战战绩表.xlsx");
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

        // 自动触发规则：每次上传按优先级匹配（upload）+ 本月最后周五的月度出勤达标奖励（monthEnd）
        String autoSummary = applyAutoTriggers(tenantId, report, req.getUploadedBy());

        return BizDtos.Result.of(true,
                "战报导入完成：" + report.getRows().size() + " 行 / 补建成员 " + created + " 人（账号密码均为 UID）"
                        + " / 恢复 " + restored + " 人 / 退出锁定 " + locked + " 人" + autoSummary);
    }

    /** 规则是否配置了自动触发方式 */
    private static boolean isAutoRule(PointRule rule) {
        return rule != null && rule.getOver() != null
                && org.springframework.util.StringUtils.hasText(rule.getOver().getTrigger());
    }

    /** 本月（归属周五所在年月）最后一个周五 */
    private static LocalDate lastFridayOfMonth(LocalDate friday) {
        YearMonth ym = YearMonth.from(friday);
        LocalDate last = ym.atEndOfMonth();
        return last.minusDays((last.getDayOfWeek().getValue() - 5 + 7) % 7);
    }

    /**
     * 战报上传后执行自动触发规则，返回追加到导入结果的摘要。
     * upload：对本次战报每行按优先级命中第一条上传型自动规则发放；
     * monthEnd：仅当本次归属周五是该月最后一个周五时，统计当月全部战报的达标次数并奖励。
     */
    private String applyAutoTriggers(String tenantId, AbyssReport report, String operator) {
        List<PointRule> enabled = ruleMapper.selectList(
                Wrappers.lambdaQuery(PointRule.class).eq(PointRule::getTenantId, tenantId).eq(PointRule::getEnabled, true));
        List<PointRule> autoRules = enabled.stream().filter(AbyssService::isAutoRule).collect(java.util.stream.Collectors.toList());
        if (autoRules.isEmpty()) return "";
        autoRules.sort(Comparator.comparingInt((PointRule r) -> r.getPriority() == null ? 99 : r.getPriority()).reversed());

        LocalDate friday = fridayOf(report);
        StringBuilder summary = new StringBuilder();
        int uploadGranted = applyUploadAutoRules(tenantId, report, friday, autoRules, operator);
        if (uploadGranted > 0) summary.append(" / 上传自动加分 ").append(uploadGranted).append(" 人次");

        boolean lastFriday = friday.equals(lastFridayOfMonth(friday));
        if (lastFriday) {
            int monthGranted = applyMonthEndAutoRules(tenantId, friday, autoRules, operator);
            if (monthGranted > 0) summary.append(" / 月末出勤奖励 ").append(monthGranted).append(" 人次");
            int absentDeducted = applyMonthEndAbsenceRules(tenantId, friday, autoRules, operator);
            if (absentDeducted > 0) summary.append(" / 月末请假扣分 ").append(absentDeducted).append(" 人次");
        }
        return summary.toString();
    }

    /** 上传型自动规则：按优先级对每行命中第一条规则发放；幂等键 = 归属周五 + 规则ID + 成员UID */
    private int applyUploadAutoRules(String tenantId, AbyssReport report, LocalDate friday, List<PointRule> autoRules, String operator) {
        int granted = 0;
        List<PointRule> uploadRules = autoRules.stream()
                .filter(r -> "upload".equalsIgnoreCase(r.getOver().getTrigger())).collect(java.util.stream.Collectors.toList());
        if (uploadRules.isEmpty() || report.getRows() == null) return 0;
        for (AbyssReport.AbyssRow row : report.getRows()) {
            if (row == null || row.getUid() == null || row.getUid().isBlank() || Boolean.TRUE.equals(row.getAbsent())) continue;
            Member m = memberService.findByAccount(tenantId, row.getUid().trim());
            if (m == null) continue;
            for (PointRule rule : uploadRules) {
                Integer pts = matchUploadAutoRule(rule, row);
                if (pts == null || pts == 0) continue;
                String key = "AUTO-U|" + friday + "|" + rule.getId() + "|" + row.getUid().trim();
                if (!markAutoOnce(tenantId, key, operator, 1)) continue;
                grantAuto(tenantId, m, pts, "自动触发·上传（" + rule.getName() + "）", operator);
                granted++;
                break; // 命中第一条即止，与手动结算的优先级语义一致
            }
        }
        return granted;
    }

    /** 上传型自动规则的单行匹配：名次区间 > 伤害门槛 > 固定分 */
    private Integer matchUploadAutoRule(PointRule rule, AbyssReport.AbyssRow row) {
        int rank = row.getRank() == null ? 999 : row.getRank();
        if (rule.getTiers() != null) {
            for (PointRule.Tier tier : rule.getTiers()) {
                if (rank >= tier.getFrom() && rank <= tier.getTo()) return tier.getPoints();
            }
        }
        if (rule.getThreshold() != null && row.getDamage() != null && row.getDamage() >= rule.getThreshold()) {
            return rule.getPoints() == null ? 0 : rule.getPoints();
        }
        return null;
    }

    /** 月末出勤型自动规则：统计归属周五在当月内的全部战报，伤害达标的周数 >= 需达标次数即奖励 */
    private int applyMonthEndAutoRules(String tenantId, LocalDate friday, List<PointRule> autoRules, String operator) {
        List<PointRule> monthRules = autoRules.stream()
                .filter(r -> "monthEnd".equalsIgnoreCase(r.getOver().getTrigger())).collect(java.util.stream.Collectors.toList());
        if (monthRules.isEmpty()) return 0;
        YearMonth ym = YearMonth.from(friday);
        List<AbyssReport> monthReports = reportMapper.selectList(
                Wrappers.lambdaQuery(AbyssReport.class).eq(AbyssReport::getTenantId, tenantId)).stream()
                .filter(r -> {
                    LocalDate f = fridayOf(r);
                    return YearMonth.from(f).equals(ym) && !f.isAfter(friday);
                }).collect(java.util.stream.Collectors.toList());
        monthReports.forEach(r -> { if (r.getRows() != null) r.getRows().forEach(AbyssService::normalizeRow); });

        int granted = 0;
        for (PointRule rule : monthRules) {
            PointRule.OverRule cfg = rule.getOver();
            long floor = cfg.getDamageFloor() == null ? 0 : cfg.getDamageFloor();
            int required = cfg.getQualifiedTimes() == null || cfg.getQualifiedTimes() < 1 ? 4 : cfg.getQualifiedTimes();
            int bonus = cfg.getBonus() == null ? 0 : cfg.getBonus();
            if (bonus == 0) continue;
            Map<String, Integer> qualifiedByUid = new HashMap<>();
            for (AbyssReport r : monthReports) {
                if (r.getRows() == null) continue;
                Set<String> seenInReport = new HashSet<>();
                for (AbyssReport.AbyssRow row : r.getRows()) {
                    if (row == null || row.getUid() == null || row.getUid().isBlank() || Boolean.TRUE.equals(row.getAbsent())) continue;
                    if (row.getDamage() == null || row.getDamage() < floor) continue;
                    String uid = row.getUid().trim();
                    if (seenInReport.add(uid)) qualifiedByUid.merge(uid, 1, Integer::sum);
                }
            }
            // 先收集达标成员，再校验幂等，通过后才写流水：避免重复上传时先发分后被幂等拦下的假象
            List<Map.Entry<String, Integer>> eligible = qualifiedByUid.entrySet().stream()
                    .filter(e -> e.getValue() >= required).collect(java.util.stream.Collectors.toList());
            String key = "AUTO-M|" + ym + "|" + rule.getId();
            if (eligible.isEmpty() || !markAutoOnce(tenantId, key, operator, eligible.size())) continue;
            for (Map.Entry<String, Integer> e : eligible) {
                Member m = memberService.findByAccount(tenantId, e.getKey());
                if (m == null) continue;
                grantAuto(tenantId, m, bonus, "自动触发·月末出勤（" + rule.getName() + "，" + e.getValue() + "/" + required + "次）", operator);
                granted++;
            }
        }
        return granted;
    }

    /**
     * 月末请假扣分：统计本月已上传战报（归属周五 <= 本次周五）中成员的请假次数，
     * 达到规则配置的次数阈值即扣分。请假 = 未参与（战报无该行 / 标记 absent / 无有效伤害）
     * 或 混三（单次挑战次数 < lowChallenge 阈值，阈值 <=0 表示不启用）。
     */
    private int applyMonthEndAbsenceRules(String tenantId, LocalDate friday, List<PointRule> autoRules, String operator) {
        List<PointRule> absenceRules = autoRules.stream()
                .filter(r -> "monthEndAbsent".equalsIgnoreCase(r.getOver().getTrigger())).collect(java.util.stream.Collectors.toList());
        if (absenceRules.isEmpty()) return 0;
        YearMonth ym = YearMonth.from(friday);
        List<AbyssReport> monthReports = reportMapper.selectList(
                Wrappers.lambdaQuery(AbyssReport.class).eq(AbyssReport::getTenantId, tenantId)).stream()
                .filter(r -> {
                    LocalDate f = fridayOf(r);
                    return YearMonth.from(f).equals(ym) && !f.isAfter(friday);
                }).collect(java.util.stream.Collectors.toList());
        int totalSessions = monthReports.size();
        if (totalSessions == 0) return 0;
        monthReports.forEach(r -> { if (r.getRows() != null) r.getRows().forEach(AbyssService::normalizeRow); });

        // 每份战报 uid -> 有效参与行（未缺席、有伤害），用于判定混三
        List<Map<String, AbyssReport.AbyssRow>> sessions = new ArrayList<>();
        for (AbyssReport r : monthReports) {
            Map<String, AbyssReport.AbyssRow> present = new HashMap<>();
            if (r.getRows() != null) {
                for (AbyssReport.AbyssRow row : r.getRows()) {
                    if (row == null || row.getUid() == null || row.getUid().isBlank()) continue;
                    if (Boolean.TRUE.equals(row.getAbsent())) continue;
                    if (row.getDamage() == null || row.getDamage() <= 0) continue;
                    present.putIfAbsent(row.getUid().trim(), row);
                }
            }
            sessions.add(present);
        }
        List<Member> activeMembers = memberMapper.selectList(
                Wrappers.lambdaQuery(Member.class).eq(Member::getTenantId, tenantId)).stream()
                .filter(AbyssService::isActive)
                .filter(m -> m.getAccount() != null && !m.getAccount().isBlank())
                .collect(java.util.stream.Collectors.toList());

        int deducted = 0;
        for (PointRule rule : absenceRules) {
            PointRule.OverRule cfg = rule.getOver();
            int threshold = cfg.getMissedTimes() == null || cfg.getMissedTimes() < 1 ? 2 : cfg.getMissedTimes();
            int penalty = Math.abs(cfg.getMissedPenalty() == null ? 0 : cfg.getMissedPenalty());
            if (penalty == 0) continue;
            int lowChallenge = cfg.getLowChallenge() == null ? 0 : cfg.getLowChallenge();
            List<Map.Entry<String, Integer>> eligible = new ArrayList<>();
            for (Member m : activeMembers) {
                String uid = m.getAccount().trim();
                int leave = 0;
                for (Map<String, AbyssReport.AbyssRow> session : sessions) {
                    AbyssReport.AbyssRow row = session.get(uid);
                    if (row == null) { leave++; continue; } // 未参与
                    if (lowChallenge > 0 && (row.getChallenges() == null || row.getChallenges() < lowChallenge)) {
                        leave++; // 混三
                    }
                }
                if (leave >= threshold) eligible.add(new java.util.AbstractMap.SimpleEntry<>(uid, leave));
            }
            String key = "AUTO-MA|" + ym + "|" + rule.getId();
            if (eligible.isEmpty() || !markAutoOnce(tenantId, key, operator, eligible.size())) continue;
            for (Map.Entry<String, Integer> e : eligible) {
                Member m = memberService.findByAccount(tenantId, e.getKey());
                if (m == null) continue;
                grantAuto(tenantId, m, -penalty,
                        "自动触发·月末请假（" + rule.getName() + "，请假 " + e.getValue() + "/" + totalSessions + " 次）", operator);
                deducted++;
            }
        }
        return deducted;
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

    /** 自动触发发放：写流水并累加成员积分 */
    private void grantAuto(String tenantId, Member m, int points, String reason, String operator) {
        PointLedger ledger = new PointLedger();
        ledger.setId(idGen.next("L", 4));
        ledger.setTenantId(tenantId);
        ledger.setMemberId(m.getId());
        ledger.setTime(LocalDateTime.now());
        ledger.setAmount(points);
        ledger.setType("auto");
        ledger.setReason(reason);
        ledger.setOperator(operator == null ? "系统" : operator);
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

    private static boolean isActive(Member m) {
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
        // 补建未登记 UID
        if (Boolean.TRUE.equals(req.getCreateMissing())) {
            result.setCreated(memberService.createMissingFromReport(tenantId, rows));
        }

        // 自动触发规则在上传时独立处理，手动结算不重复命中
        List<PointRule> rules = ruleMapper.selectList(
                Wrappers.lambdaQuery(PointRule.class).eq(PointRule::getTenantId, tenantId).eq(PointRule::getEnabled, true)).stream()
                .filter(r -> !isAutoRule(r)).collect(java.util.stream.Collectors.toList());
        rules.sort(Comparator.comparingInt((PointRule r) -> r.getPriority() == null ? 99 : r.getPriority()).reversed());

        for (AbyssReport.AbyssRow row : rows) {
            if (Boolean.TRUE.equals(row.getAbsent())) continue;
            if (Boolean.TRUE.equals(row.getUnregistered()) && !Boolean.TRUE.equals(req.getCreateMissing())) continue;
            Member m = memberService.findByAccount(tenantId, row.getUid());
            if (m == null) { result.issue("未登记 UID " + row.getUid()); continue; }

            int award = 0;
            String hit = "";
            for (PointRule rule : rules) {
                Integer pts = matchRule(rule, row);
                if (pts != null) { award = pts; hit = rule.getName(); break; }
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

    private Integer matchRule(PointRule rule, AbyssReport.AbyssRow row) {
        int rank = row.getRank() == null ? 999 : row.getRank();
        int challenges = row.getChallenges() == null ? 0 : row.getChallenges();
        if (rule.getOver() != null && rank > rule.getOver().getRank() && challenges >= rule.getOver().getMinChallenges()) {
            return rule.getOver().getPoints();
        }
        if (rule.getTiers() != null) {
            for (PointRule.Tier tier : rule.getTiers()) {
                if (rank >= tier.getFrom() && rank <= tier.getTo()) return tier.getPoints();
            }
        }
        if ("damage".equals(rule.getType()) && row.getDamage() != null) {
            return rule.getPoints() == null ? 0 : rule.getPoints();
        }
        return null;
    }
}
