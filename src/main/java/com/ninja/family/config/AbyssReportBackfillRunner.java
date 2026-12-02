package com.ninja.family.config;

import com.ninja.family.service.AbyssService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 历史战报回填：文件名带挑战日期时，以文件名为权威修正 date / week / title。
 * 幂等，只更新解析结果不同的行；不删除历史战报，避免影响既有积分流水。
 */
@Slf4j
@Component
@Order(3)
@ConditionalOnProperty(name = "family.abyss.backfill", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class AbyssReportBackfillRunner implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT id, file, date, week, title FROM t_abyss_report");
            int updated = 0;
            for (Map<String, Object> row : rows) {
                LocalDate date = AbyssService.parseReportDate(str(row.get("file")));
                if (date == null) continue;
                String iso = date.toString();
                String title = "深渊战报 · " + iso;
                if (iso.equals(str(row.get("date"))) && iso.equals(str(row.get("week")))
                        && title.equals(str(row.get("title")))) continue;
                jdbcTemplate.update(
                        "UPDATE t_abyss_report SET date = ?, week = ?, title = ? WHERE id = ?",
                        iso, iso, title, str(row.get("id")));
                updated++;
            }
            if (updated > 0) log.info("深渊战报文件名日期回填完成：修正 {} 份历史战报", updated);
        } catch (Exception e) {
            log.warn("深渊战报文件名日期回填失败（不影响启动）", e);
        }
    }

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
