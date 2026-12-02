package com.ninja.family.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * GeoJSON 三级下钻所需表结构的幂等初始化器。
 *
 * <p>本项目未引入 Flyway / Liquibase，且 spring.sql.init.mode=never，
 * db/migration 下的脚本不会被自动执行（需人工导库）。为避免"重启后端却没建表"，
 * 这里在启动时用 JdbcTemplate 幂等补齐表结构：
 * <ul>
 *   <li>CREATE TABLE IF NOT EXISTS —— 表已存在则跳过；</li>
 *   <li>t_member.region_code 先查 information_schema 再决定是否 ALTER。</li>
 * </ul>
 * 失败只告警不阻断启动（如账号无 DDL 权限时仍可正常提供其它功能）。
 */
@Slf4j
@Component
@Order(1)
@ConditionalOnProperty(name = "family.geo.auto-schema", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class GeoSchemaInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS t_geo_region (
                      adcode VARCHAR(6) NOT NULL COMMENT '6位行政区划码',
                      parent_adcode VARCHAR(6) NOT NULL COMMENT '父级adcode，国家级为100000',
                      level TINYINT NOT NULL COMMENT '1省 2市 3区县',
                      name VARCHAR(64) NOT NULL,
                      short_name VARCHAR(64),
                      center JSON COMMENT '[lng,lat] 标注点',
                      centroid JSON COMMENT '[lng,lat] 几何中心',
                      enabled TINYINT NOT NULL DEFAULT 1,
                      PRIMARY KEY (adcode), KEY idx_geo_parent (parent_adcode), KEY idx_geo_level (level)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='全国行政区元数据（GeoJSON 下钻用）'
                    """);
            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS t_geo_geometry (
                      adcode VARCHAR(6) NOT NULL,
                      name VARCHAR(64),
                      geojson JSON NOT NULL COMMENT '下级要素 FeatureCollection 切片',
                      updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                      PRIMARY KEY (adcode)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行政区 GeoJSON 边界切片'
                    """);
            ensureMemberRegionCode();
            log.info("Geo 下钻表结构就绪（t_geo_region / t_geo_geometry / t_member.region_code）");
        } catch (Exception e) {
            log.warn("Geo 下钻表结构初始化失败（数据库账号需 CREATE/ALTER 权限）。"
                            + "处理：① 用有 DDL 权限的账号执行 GRANT CREATE, ALTER ON ninja3_family.* TO 当前账号; "
                            + "② 或手动执行 db/migration/V20261130__geo_drilldown.sql 建表。", e);
        }
    }

    /** MySQL 不支持 ADD COLUMN IF NOT EXISTS，先查 information_schema 再决定是否加列。 */
    private void ensureMemberRegionCode() {
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_member' AND COLUMN_NAME = 'region_code'",
                Integer.class);
        if (exists != null && exists > 0) return;
        jdbcTemplate.execute("ALTER TABLE t_member ADD COLUMN region_code VARCHAR(6) COMMENT '所在区县6位码，用于地区下钻聚合'");
        log.info("t_member 已新增 region_code 列");
    }
}
