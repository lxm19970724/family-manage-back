package com.ninja.family.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ninja.family.entity.Redemption;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.RedemptionMapper;
import com.ninja.family.mapper.RewardItemMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 越权修复回归测试（P0-1）：验证个人兑换单接口的 memberId 过滤确实进入 SQL 条件。
 * 不连数据库——通过捕获传入 mapper 的 QueryWrapper 检查 SQL 片段。
 */
class RedemptionServicePageTest {

    private RedemptionService service;
    private RedemptionMapper redemptionMapper;

    @BeforeEach
    void setUp() {
        // 初始化 MyBatis-Plus lambda 字段缓存（纯单元测试无 Spring 上下文，需手动触发）
        com.baomidou.mybatisplus.core.MybatisConfiguration mpConfig =
                new com.baomidou.mybatisplus.core.MybatisConfiguration();
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(
                new org.apache.ibatis.builder.MapperBuilderAssistant(mpConfig, Redemption.class.getName()),
                Redemption.class);
        service = new RedemptionService(
                mock(RewardItemMapper.class),
                mock(MemberMapper.class),
                mock(PointService.class),
                mock(IdGenerator.class));
        redemptionMapper = mock(RedemptionMapper.class);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "baseMapper", redemptionMapper);
        IPage<Redemption> emptyPage = new Page<>(1, 10);
        when(redemptionMapper.selectPage(any(), any())).thenReturn(emptyPage);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private String capturedSql() {
        ArgumentCaptor<LambdaQueryWrapper> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(redemptionMapper).selectPage(any(), captor.capture());
        return captor.getValue().getSqlSegment();
    }

    @Test
    void memberIdFilterIsAppliedForPersonalQuery() {
        service.page("T001", "M12345", null, null, 1, 10);
        String sql = capturedSql();
        assertTrue(sql.contains("member_id"), "个人查询必须带 member_id 过滤条件，实际 SQL: " + sql);
    }

    @Test
    void adminQueryWithoutMemberIdHasNoMemberFilter() {
        service.page("T001", null, null, null, 1, 10);
        String sql = capturedSql();
        assertFalse(sql.contains("member_id"), "管理端全量查询不应带 member_id 过滤，实际 SQL: " + sql);
    }
}
