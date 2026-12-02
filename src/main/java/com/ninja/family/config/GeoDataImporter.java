package com.ninja.family.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.InputStream;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** 每批提交条数：控制单次 SQL 体积，避免 max_allowed_packet 限制。 */
class GeoBatchSize {
    static final int REGIONS = 200;
    static final int GEOMETRY = 20;
}

/**
 * 幂等导入全国行政区元数据与 GeoJSON 边界切片（classpath:geo-data/*.json）。
 *
 * <p>仅当 t_geo_region 为空时导入，避免每次重启重复灌数据、也不覆盖人工修正。
 * 依赖 {@link GeoSchemaInitializer} 先建表（@Order(1) → 本类 @Order(2)）。
 */
@Slf4j
@Component
@Order(2)
@ConditionalOnProperty(name = "family.geo.auto-import", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class GeoDataImporter implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final PlatformTransactionManager txManager;

    @Override
    public void run(ApplicationArguments args) {
        try {
            // 建表器若因账号无 DDL 权限失败，这里先探测表是否存在，避免抛出一大段 BadSqlGrammarException。
            Long tableCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.TABLES "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_geo_region'",
                    Long.class);
            if (tableCount == null || tableCount == 0) {
                log.warn("Geo 表 t_geo_region 不存在（数据库账号缺少 CREATE/ALTER 权限），跳过自动导入。"
                        + "请用有 DDL 权限的账号执行 V20261130__geo_drilldown.sql 建表并导入 import-geo.sql，或为当前账号授权。");
                return;
            }
            Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_geo_region", Long.class);
            if (count != null && count > 0) {
                log.info("Geo 行政区数据已存在（{} 条），跳过导入", count);
                return;
            }
            log.info("首次启动：导入全国行政区与 GeoJSON 边界切片（约 25MB，首次启动会稍慢）...");
            // 事务内导入：任一批失败整体回滚，避免半途失败留下不完整数据导致下次跳过。
            new TransactionTemplate(txManager).executeWithoutResult(status -> {
                try {
                    importRegions();
                    importGeometry();
                } catch (Exception e) {
                    throw new IllegalStateException("Geo 数据导入失败", e);
                }
            });
            Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_geo_region", Long.class);
            log.info("Geo 数据导入完成：行政区 {} 条", total);
        } catch (Exception e) {
            log.warn("Geo 数据导入失败，可手动执行 geo-data/import-geo.sql", e);
        }
    }

    private void importRegions() throws Exception {
        JsonNode root = readJson("geo-data/geo-regions.json");
        List<JsonNode> rows = new ArrayList<>();
        root.forEach(rows::add);
        final String sql = "INSERT IGNORE INTO t_geo_region "
                + "(adcode, parent_adcode, level, name, short_name, center, centroid, enabled) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, 1)";
        for (int from = 0; from < rows.size(); from += GeoBatchSize.REGIONS) {
            final List<JsonNode> batch = rows.subList(from, Math.min(from + GeoBatchSize.REGIONS, rows.size()));
            jdbcTemplate.batchUpdate(sql, new BatchPreparedStatementSetter() {
                @Override
                public void setValues(PreparedStatement ps, int i) throws SQLException {
                    JsonNode n = batch.get(i);
                    ps.setString(1, n.path("adcode").asText());
                    ps.setString(2, n.path("parentAdcode").asText());
                    ps.setInt(3, n.path("level").asInt());
                    ps.setString(4, n.path("name").asText());
                    ps.setString(5, n.hasNonNull("shortName") ? n.path("shortName").asText() : null);
                    ps.setString(6, arr(n, "center"));
                    ps.setString(7, arr(n, "centroid"));
                }

                @Override
                public int getBatchSize() {
                    return batch.size();
                }
            });
        }
        log.info("  行政区元数据 {} 条", rows.size());
    }

    private void importGeometry() throws Exception {
        JsonNode root = readJson("geo-data/geo-geometry.json");
        List<Map.Entry<String, JsonNode>> rows = new ArrayList<>();
        Iterator<Map.Entry<String, JsonNode>> it = root.fields();
        while (it.hasNext()) rows.add(it.next());
        final String sql = "INSERT IGNORE INTO t_geo_geometry (adcode, name, geojson) VALUES (?, ?, ?)";
        for (int from = 0; from < rows.size(); from += GeoBatchSize.GEOMETRY) {
            final List<Map.Entry<String, JsonNode>> batch =
                    rows.subList(from, Math.min(from + GeoBatchSize.GEOMETRY, rows.size()));
            jdbcTemplate.batchUpdate(sql, new BatchPreparedStatementSetter() {
                @Override
                public void setValues(PreparedStatement ps, int i) throws SQLException {
                    Map.Entry<String, JsonNode> e = batch.get(i);
                    ps.setString(1, e.getKey());
                    ps.setString(2, e.getValue().path("name").asText());
                    ps.setString(3, e.getValue().path("geojson").toString());
                }

                @Override
                public int getBatchSize() {
                    return batch.size();
                }
            });
        }
        log.info("  边界切片 {} 份", rows.size());
    }

    private JsonNode readJson(String path) throws Exception {
        try (InputStream in = new ClassPathResource(path).getInputStream()) {
            return objectMapper.readTree(in);
        }
    }

    private static String arr(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return (v == null || v.isNull()) ? null : v.toString();
    }
}
