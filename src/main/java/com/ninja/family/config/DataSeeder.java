package com.ninja.family.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ninja.family.entity.*;
import com.ninja.family.mapper.*;
import com.ninja.family.service.PasswordHasher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 幂等种子数据：首次启动写入，供前端联调。已有数据时跳过。
 * 默认关闭（family.seed.enabled=false）——从头新建租户测试时不应被演示数据污染。
 * 需要演示数据时显式配置 family.seed.enabled=true 开启。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "family.seed.enabled", havingValue = "true")
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {
    private static final String TENANT_ID = "T001";
    private final TenantMapper tenantMapper;
    private final FamilyUserMapper userMapper;
    private final MemberMapper memberMapper;
    private final TenantConfigMapper configMapper;
    private final PointRuleMapper ruleMapper;
    private final AbyssReportMapper reportMapper;
    private final RewardItemMapper itemMapper;
    private final AnnouncementMapper announcementMapper;
    private final MomentMapper momentMapper;
    private final PasswordHasher hasher;
    private final ObjectMapper om = new ObjectMapper();

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (tenantMapper.selectById(TENANT_ID) != null) {
            log.info("种子数据已存在，跳过初始化");
            return;
        }
        log.info("初始化家族演示数据 ...");
        seedTenant();
        seedUsers();
        seedMembers();
        seedConfig();
        seedRules();
        seedReport();
        seedItems();
        seedContent();
        log.info("种子数据初始化完成");
    }

    private void seedTenant() {
        Tenant t = new Tenant();
        t.setId(TENANT_ID);
        t.setName("箱庭·潇湘雨轩");
        t.setShortName("潇湘雨轩");
        t.setServer("星渊一区");
        t.setLevel(6);
        t.setLeader("烟火");
        t.setCap(100);
        t.setRegistrationRegion("上海市");
        t.setFounded(LocalDate.of(2021, 10, 11));
        t.setMotto("以家族为舟，共赴星渊");
        t.setCreatedAt(LocalDateTime.of(2025, 1, 8, 10, 0));
        t.setPlan("旗舰版");
        t.setSeats(100);
        t.setExpireAt(LocalDate.of(2027, 1, 8));
        t.setStatus("active");
        tenantMapper.insert(t);
    }

    private void seedUsers() {
        String hash = hasher.hash("Xy@2026#seed");
        String[][] users = {
                {"429108139", "大明子呦i", "admin", "M001"},
                {"715805542", "烟火", "leader", "M002"},
                {"610466469", "麋鹿不迷路", "elder", "M003"},
                {"200116265", "凉白开", "member", "M004"},
                {"dev@xingyuan", "平台管理员", "admin", null},
        };
        for (String[] u : users) {
            FamilyUser fu = new FamilyUser();
            fu.setId(UUID.randomUUID().toString());
            fu.setTenantId(TENANT_ID);
            fu.setAccount(u[0]);
            fu.setPasswordHash(hash);
            fu.setName(u[1]);
            fu.setRole(u[2]);
            fu.setMemberId(u[3]);
            fu.setStatus("active");
            fu.setCreatedAt(LocalDateTime.now());
            userMapper.insert(fu);
        }
    }

    private void seedMembers() {
        String[] provinces = {"上海市", "广东省", "四川省", "浙江省", "江苏省", "湖北省", "北京市"};
        String[] cities = {"上海市", "深圳市", "成都市", "杭州市", "南京市", "武汉市", "北京市"};
        String[] districts = {"浦东新区", "南山区", "武侯区", "西湖区", "鼓楼区", "洪山区", "朝阳区"};
        String[] names = {"大明子呦i", "烟火", "麋鹿不迷路", "凉白开", "星野", "流光", "浅蓝", "南國战神"};
        String[] uids = {"429108139", "715805542", "610466469", "200116265", "900000005", "900000006", "900000007", "900000008"};
        String[] roles = {"admin", "leader", "elder", "member", "member", "vice", "member", "elder"};

        for (int i = 0; i < 100; i++) {
            Member m = new Member();
            m.setId(String.format("M%03d", i + 1));
            m.setTenantId(TENANT_ID);
            if (i < uids.length) {
                m.setAccount(uids[i]);
                m.setName(names[i]);
                m.setNameDisplay(names[i]);
                m.setRole(roles[i]);
            } else {
                m.setAccount(String.valueOf(900000001L + i));
                m.setName("成员" + (i + 1));
                m.setNameDisplay("成员" + (i + 1));
                m.setRole("member");
            }
            m.setTitle(i % 3 == 0 ? "豪杰" : i % 3 == 1 ? "精英" : "新锐");
            m.setPoints(100 + (i * 37) % 900);
            m.setFrozen(0);
            m.setStatus("active");
            m.setAccountStatus("active");
            m.setJoinDate(LocalDate.of(2025, 1, 8).plusDays(i));
            m.setTeam("T" + (i % 6 + 1));
            m.setCaptain(i % 6 == 0);
            m.setChallengeCount(20 + (i * 13) % 80);
            int p = i % provinces.length;
            m.setProvince(provinces[p]);
            m.setCity(cities[p]);
            m.setDistrict(districts[p]);
            Map<String, String> source = new HashMap<>();
            source.put("account", "excel");
            source.put("name", "excel");
            source.put("role", "synthetic");
            m.setSource(source);
            memberMapper.insert(m);
        }
    }

    private void seedConfig() {
        TenantConfig c = new TenantConfig();
        c.setId(TENANT_ID);
        c.setTenantId(TENANT_ID);
        List<TenantConfig.Title> titles = new ArrayList<>();
        titles.add(title("TT1", "豪杰", "var(--brand-purple)", "家族核心贡献者"));
        titles.add(title("TT2", "精英", "var(--color-info)", "活跃贡献成员"));
        titles.add(title("TT3", "新锐", "var(--brand-coral)", "新晋成员"));
        c.setTitles(titles);
        List<TenantConfig.Team> teams = new ArrayList<>();
        String[] teamNames = {"一队·星渊", "二队·逐月", "三队·破晓", "四队·流光", "五队·长风", "六队·归途"};
        for (int i = 0; i < teamNames.length; i++) {
            TenantConfig.Team t = new TenantConfig.Team();
            t.setId("T" + (i + 1));
            t.setName(teamNames[i]);
            t.setNote("队伍" + (i + 1));
            teams.add(t);
        }
        c.setTeams(teams);
        c.setPointRoles(new ArrayList<>(List.of("leader", "vice", "elder")));
        c.setDistributedAccounts(new ArrayList<>(List.of("dev@xingyuan", "429108139")));
        configMapper.insert(c);
    }

    private TenantConfig.Title title(String id, String name, String color, String desc) {
        TenantConfig.Title t = new TenantConfig.Title();
        t.setId(id); t.setName(name); t.setColor(color); t.setDescription(desc); return t;
    }

    private void seedRules() {
        PointRule rank = new PointRule();
        rank.setId("R1"); rank.setTenantId(TENANT_ID); rank.setName("排名积分");
        rank.setDescription("按战报名次发放积分"); rank.setType("rank"); rank.setEnabled(true); rank.setPriority(10);
        List<PointRule.Tier> tiers = new ArrayList<>();
        tiers.add(tier(1, 10, 50)); tiers.add(tier(11, 30, 30)); tiers.add(tier(31, 60, 15)); tiers.add(tier(61, 92, 5));
        rank.setTiers(tiers);
        PointRule.OverRule over = new PointRule.OverRule(); over.setRank(60); over.setMinChallenges(10); over.setPoints(10);
        rank.setOver(over);
        ruleMapper.insert(rank);
    }

    private PointRule.Tier tier(int from, int to, int points) {
        PointRule.Tier t = new PointRule.Tier(); t.setFrom(from); t.setTo(to); t.setPoints(points); return t;
    }

    private void seedReport() {
        AbyssReport report = new AbyssReport();
        report.setId("AR001");
        report.setTenantId(TENANT_ID);
        report.setTitle("深渊战报 · 第 46 周");
        report.setFile("abyss-week46.xlsx");
        report.setWeek("2026-W46");
        report.setDate("2026-11-13");
        report.setUploadedAt(LocalDateTime.of(2026, 11, 13, 10, 0));
        report.setUploadedBy("烟火");
        List<AbyssReport.AbyssRow> rows = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            AbyssReport.AbyssRow r = new AbyssReport.AbyssRow();
            r.setRank(i + 1);
            String uid = i < 99 ? (i < 8 ? new String[]{"715805542","610466469","200116265","900000005","900000006","900000007","900000008","429108139"}[i]
                    : String.valueOf(900000001L + i)) : "702084278";
            String nm = i < 8 ? new String[]{"烟火","麋鹿不迷路","凉白开","星野","流光","浅蓝","南國战神","大明子呦i"}[i] : "成员" + (i + 1);
            r.setUid(uid); r.setName(nm); r.setNameDisplay(nm);
            r.setDamage(i >= 92 ? 0L : 500000L - (long) i * 4200);
            r.setChallenges(i >= 92 ? 0 : 20 - i % 10);
            r.setAbsent(i >= 92);
            r.setQualified(i < 60 && i < 92);
            r.setUnregistered(i == 99);
            rows.add(r);
        }
        report.setRows(rows);
        reportMapper.insert(report);
    }

    private void seedItems() {
        Object[][] items = {
                {"I001", "星渊头像框", "限定头像框", 500, 20, 1},
                {"I002", "豪杰称号", "稀有称号", 1200, 10, 1},
                {"I003", "月卡·星辉", "30 天月卡", 800, 50, 2},
                {"I004", "资源礼包", "游戏资源礼包", 300, 100, 5},
        };
        for (Object[] it : items) {
            RewardItem item = new RewardItem();
            item.setId((String) it[0]); item.setTenantId(TENANT_ID); item.setName((String) it[1]); item.setDescription((String) it[2]);
            item.setCost((Integer) it[3]); item.setStock((Integer) it[4]); item.setLimitCount((Integer) it[5]);
            item.setStatus("on"); item.setGlyph("新"); itemMapper.insert(item);
        }
    }

    private void seedContent() {
        Announcement a = new Announcement();
        a.setId("A001"); a.setTenantId(TENANT_ID); a.setKind("公告"); a.setTitle("家族招募公告");
        a.setContent("欢迎加入箱庭·潇湘雨轩，一起征战星渊！"); a.setPinned(true);
        a.setStatus("published"); a.setPublishedAt(LocalDateTime.of(2026, 11, 20, 9, 0));
        a.setPublisher("烟火"); a.setAuto(false);
        announcementMapper.insert(a);

        Moment m = new Moment();
        m.setId("P0001"); m.setTenantId(TENANT_ID); m.setMemberId("200116265");
        m.setContent("本周深渊打得很开心，感谢大家！"); m.setImages(new ArrayList<>());
        m.setTime(LocalDateTime.of(2026, 11, 21, 20, 30)); m.setLikes(12);
        List<Moment.Comment> comments = new ArrayList<>();
        Moment.Comment c = new Moment.Comment(); c.setName("烟火"); c.setText("继续保持！"); comments.add(c);
        m.setComments(comments);
        momentMapper.insert(m);
    }
}
