package com.ninja.family.service;

import com.ninja.family.entity.AbyssReport;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.PointRule;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RuleEngineV2Test {

    private PointRule rule(PointRule.OverRule.Action action, PointRule.OverRule.Condition... conds) {
        PointRule r = new PointRule();
        r.setId("R-TEST");
        r.setName("测试规则");
        PointRule.OverRule o = new PointRule.OverRule();
        o.setSpecVersion(2);
        o.setTriggerType("ON_UPLOAD");
        o.setScope("ABYSS_ROW");
        o.setConditionJoin("AND");
        o.setConditions(Arrays.asList(conds));
        o.setAction(action);
        r.setOver(o);
        return r;
    }

    private PointRule.OverRule.Condition cond(String field, String op, Object value) {
        PointRule.OverRule.Condition c = new PointRule.OverRule.Condition();
        c.setField(field); c.setOp(op); c.setValue(value);
        return c;
    }

    private RuleEngineService.Subject subject(int rank, long damage, int leaveMonth, int qualifiedMonth) {
        Member m = new Member();
        m.setAccount("123456"); m.setNameDisplay("测试成员"); m.setPoints(100);
        AbyssReport.AbyssRow row = new AbyssReport.AbyssRow();
        row.setRank(rank); row.setDamage(damage); row.setChallenges(10); row.setUid("123456");
        RuleEngineService.MonthlyStat stat = new RuleEngineService.MonthlyStat();
        stat.setLeave(leaveMonth); stat.setQualified(qualifiedMonth); stat.setPresent(4 - leaveMonth);
        RuleEngineService.Subject s = RuleEngineService.Subject.of(m, row, stat);
        return s;
    }

    @Test
    void fixedDeductWhenDamageBelowFloor() {
        PointRule.OverRule.Action action = new PointRule.OverRule.Action();
        action.setMode("FIXED"); action.setPoints(-20);
        PointRule r = rule(action, cond("damage", "lt", 44000000));
        RuleEngineService engine = new RuleEngineService(null, null, null, null, null, null);

        assertEquals(-20, engine.evaluate(r, subject(50, 40000000L, 0, 0), null));
        assertNull(engine.evaluate(r, subject(50, 50000000L, 0, 0), null));
    }

    @Test
    void tierActionMatchesRank() {
        PointRule.OverRule.Action action = new PointRule.OverRule.Action();
        action.setMode("TIER");
        action.setTiers(Arrays.asList(
                new PointRule.Tier() {{ setFrom(1); setTo(5); setPoints(40); }},
                new PointRule.Tier() {{ setFrom(6); setTo(10); setPoints(35); }}));
        PointRule r = rule(action, cond("damage", "gte", 44000000));
        RuleEngineService engine = new RuleEngineService(null, null, null, null, null, null);

        assertEquals(40, engine.evaluate(r, subject(3, 50000000L, 0, 0), null));
        assertEquals(35, engine.evaluate(r, subject(8, 50000000L, 0, 0), null));
        assertNull(engine.evaluate(r, subject(50, 50000000L, 0, 0), null));
    }

    @Test
    void leaveAbsenceRuleDeducts() {
        PointRule.OverRule.Action action = new PointRule.OverRule.Action();
        action.setMode("FIXED"); action.setPoints(-20);
        PointRule r = rule(action, cond("leaveMonth", "gte", 2));
        RuleEngineService engine = new RuleEngineService(null, null, null, null, null, null);

        assertEquals(-20, engine.evaluate(r, subject(50, 0, 3, 0), null));
        assertNull(engine.evaluate(r, subject(50, 0, 1, 0), null));
    }

    @Test
    void formulaAndCapRespected() {
        PointRule.OverRule.Action action = new PointRule.OverRule.Action();
        action.setMode("FORMULA"); action.setFormula("damage/1000000"); action.setCap(50);
        PointRule r = rule(action, cond("damage", "gte", 1));
        RuleEngineService engine = new RuleEngineService(null, null, null, null, null, null);

        assertEquals(45, engine.evaluate(r, subject(1, 45000000L, 0, 0), null));
        assertEquals(50, engine.evaluate(r, subject(1, 99000000L, 0, 0), null));
    }
}
