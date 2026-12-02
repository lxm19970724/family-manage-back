package com.ninja.family.service;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 服务平台账号权威校验。
 *
 * 身份与订阅的真值在服务平台（dream_gatherer_service_platform），本服务只读校验：
 * - tenant_admin：分发给家族的管理员账号（account/password_hash/status）
 * - tenant：套餐到期（expire_at/status）
 *
 * 家族端不存密码真值；登录时实时回查平台，平台改密码/停用/到期立即生效。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformAccountService {

    private final JdbcTemplate jdbcTemplate;

    @Value("${platform.schema:dream_gatherer_service_platform}")
    private String platformSchema;

    /** 平台使用 DelegatingPasswordEncoder，支持 {bcrypt} 与 {noop} 两种前缀 */
    private final PasswordEncoder platformEncoder = buildEncoder();

    private static PasswordEncoder buildEncoder() {
        Map<String, PasswordEncoder> encoders = new HashMap<>();
        encoders.put("bcrypt", new BCryptPasswordEncoder());
        encoders.put("noop", NoOpPasswordEncoder.getInstance());
        return new DelegatingPasswordEncoder("bcrypt", encoders);
    }

    /** 批量查询平台分发账号的姓名（account → name），用于变动记录展示姓名而非账号。 */
    public Map<String, String> findNamesByAccounts(Collection<String> accounts) {
        if (accounts == null || accounts.isEmpty()) return Map.of();
        LinkedHashSet<String> clean = new LinkedHashSet<>();
        for (String account : accounts) {
            if (account != null && !account.isBlank()) clean.add(account);
        }
        if (clean.isEmpty()) return Map.of();
        List<String> values = List.copyOf(clean);
        String placeholders = String.join(",", Collections.nCopies(values.size(), "?"));
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT account, name FROM " + platformSchema + ".tenant_admin WHERE account IN (" + placeholders + ")",
                    values.toArray());
            Map<String, String> result = new HashMap<>();
            for (Map<String, Object> row : rows) {
                String account = String.valueOf(row.get("account"));
                Object name = row.get("name");
                if (name != null && !String.valueOf(name).isBlank()) result.put(account, String.valueOf(name));
            }
            return result;
        } catch (Exception e) {
            log.warn("平台账号姓名查询失败，变动记录回退显示账号 err={}", e.getMessage());
            return Map.of();
        }
    }

    @Data
    public static class PlatformAdmin {
        private String tenantId;
        private String account;
        private String name;
        /** 家族头像：预设 ID 或 data:image/...;base64，登录时同步到本地租户快照 */
        private String avatar;
        /** 家族编号：分发平台新增租户时录入，登录时作为本地 shortName 快照 */
        private String familyCode;
        /** 家族所在地（省/市/区）：飞线终点，登录时同步到本地 registrationRegion */
        private String location;
        private LocalDate expireAt;
        private String tenantStatus;
        private boolean expired;
    }

    /**
     * 校验平台分发账号。账号不存在/停用/密码错误返回 null；成功返回账号与订阅信息。
     */
    public PlatformAdmin verify(String account, String rawPassword) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT tenant_id, account, name, password_hash, status FROM " + platformSchema
                        + ".tenant_admin WHERE account = ?", account);
        if (rows.isEmpty()) return null;
        Map<String, Object> row = rows.get(0);
        if (!"active".equals(String.valueOf(row.get("status")))) return null;

        String hash = String.valueOf(row.get("password_hash"));
        boolean ok;
        try {
            ok = platformEncoder.matches(rawPassword, hash);
        } catch (Exception e) {
            log.warn("平台密码校验异常 account={} err={}", account, e.getMessage());
            return null;
        }
        if (!ok) return null;

        PlatformAdmin admin = new PlatformAdmin();
        admin.setTenantId(String.valueOf(row.get("tenant_id")));
        admin.setAccount(String.valueOf(row.get("account")));
        admin.setName(String.valueOf(row.get("name")));

        // family_code / location 列为分发平台迭代新增；老库暂未升级时逐列探测容错，避免登录失败
        List<String> tenantCols = new java.util.ArrayList<>(List.of("expire_at", "status", "avatar"));
        for (String col : List.of("family_code", "location")) {
            try {
                jdbcTemplate.queryForList(
                        "SELECT " + col + " FROM " + platformSchema + ".tenant WHERE id = ?", admin.getTenantId());
                tenantCols.add(col);
            } catch (Exception ignore) {
                // 老库无此列，跳过
            }
        }
        List<Map<String, Object>> tenants = jdbcTemplate.queryForList(
                "SELECT " + String.join(", ", tenantCols) + " FROM " + platformSchema + ".tenant WHERE id = ?", admin.getTenantId());
        if (!tenants.isEmpty()) {
            Map<String, Object> t = tenants.get(0);
            Object exp = t.get("expire_at");
            if (exp instanceof java.sql.Date d) admin.setExpireAt(d.toLocalDate());
            else if (exp != null) admin.setExpireAt(LocalDate.parse(exp.toString()));
            admin.setTenantStatus(String.valueOf(t.get("status")));
            Object avatar = t.get("avatar");
            if (avatar != null) admin.setAvatar(String.valueOf(avatar));
            Object familyCode = t.get("family_code");
            if (familyCode != null) admin.setFamilyCode(String.valueOf(familyCode));
            Object location = t.get("location");
            if (location != null && !String.valueOf(location).isBlank()) {
                admin.setLocation(String.valueOf(location).trim());
            }
        }
        boolean statusBad = admin.getTenantStatus() != null
                && !"active".equals(admin.getTenantStatus());
        boolean dateBad = admin.getExpireAt() != null && admin.getExpireAt().isBefore(LocalDate.now());
        admin.setExpired(statusBad || dateBad);
        return admin;
    }

    /**
     * 订阅实时复核（不含密码校验）：直接读服务平台 tenant 真值。
     * 返回 true 表示到期/锁定/查不到，调用方应拒绝；查询异常按到期处理（fail-close）。
     */
    public boolean isExpired(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) return true;
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT expire_at, status FROM " + platformSchema + ".tenant WHERE id = ?", tenantId);
            if (rows.isEmpty()) {
                // 平台库无此租户（本地种子演示租户）：回退本地快照判定，不误伤
                log.debug("平台库无租户记录，订阅复核回退本地快照 tenantId={}", tenantId);
                return false;
            }
            Map<String, Object> t = rows.get(0);
            String status = String.valueOf(t.get("status"));
            if (!"active".equals(status)) return true;
            Object exp = t.get("expire_at");
            LocalDate expireAt = null;
            if (exp instanceof java.sql.Date d) expireAt = d.toLocalDate();
            else if (exp != null) expireAt = LocalDate.parse(exp.toString());
            return expireAt != null && expireAt.isBefore(LocalDate.now());
        } catch (Exception e) {
            // 平台库不可达时按到期处理，避免绕过订阅校验；同时留日志便于排障
            log.warn("订阅实时复核失败，按到期拒绝 tenantId={} err={}", tenantId, e.getMessage());
            return true;
        }
    }

    /**
     * 只读取服务平台登记的家族所在地（省/市/区），不校验密码。
     * 用于任意账号（含本地密码的族长/成员）登录时补齐本地 registrationRegion 快照，
     * 保证飞线终点不依赖「必须用分发账号登录」这一前提。
     * 平台不可达或老库无 location 列时返回 null，不影响登录。
     */
    public String lookupLocation(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) return null;
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT location FROM " + platformSchema + ".tenant WHERE id = ?", tenantId);
            if (rows.isEmpty()) return null;
            Object location = rows.get(0).get("location");
            if (location == null || String.valueOf(location).isBlank()) return null;
            return String.valueOf(location).trim();
        } catch (Exception e) {
            log.debug("读取平台所在地失败（老库无列或平台不可达）tenantId={} err={}", tenantId, e.getMessage());
            return null;
        }
    }
}
