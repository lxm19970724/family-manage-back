package com.ninja.family.service;

import com.ninja.family.common.BusinessException;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.PointApplyItem;
import com.ninja.family.entity.PointApplication;
import com.ninja.family.entity.PointLedger;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.PointApplyItemMapper;
import com.ninja.family.mapper.PointApplicationMapper;
import com.ninja.family.mapper.PointLedgerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 加分项配置 + 申请 + 审批：审批通过才加分、幂等保护、驳回不加分。 */
class PointApplyTest {

    private PointApplyService service;
    private PointApplyItemMapper itemMapper;
    private PointApplicationMapper appMapper;
    private MemberMapper memberMapper;
    private PointLedgerMapper ledgerMapper;

    @BeforeEach
    void setUp() {
        itemMapper = mock(PointApplyItemMapper.class);
        appMapper = mock(PointApplicationMapper.class);
        memberMapper = mock(MemberMapper.class);
        ledgerMapper = mock(PointLedgerMapper.class);
        service = new PointApplyService(itemMapper, memberMapper, ledgerMapper, new IdGenerator());
        ReflectionTestUtils.setField(service, "baseMapper", appMapper);
    }

    private PointApplyItem item(String status) {
        PointApplyItem item = new PointApplyItem();
        item.setId("PAI1"); item.setTenantId("T001"); item.setName("深渊全勤");
        item.setPoints(5); item.setStatus(status);
        return item;
    }

    private PointApplication pending() {
        PointApplication app = new PointApplication();
        app.setId("PA0001"); app.setTenantId("T001"); app.setMemberId("M001");
        app.setItemName("深渊全勤"); app.setPoints(5); app.setStatus("pending");
        return app;
    }

    @Test
    void submitLocksPointsAndRejectsDisabledItem() {
        when(itemMapper.selectById("PAI1")).thenReturn(item("on"));
        when(memberMapper.selectById("M001")).thenReturn(member());
        PointApplication app = service.submit("T001", "M001", req());
        assertEquals(5, app.getPoints());
        assertEquals("pending", app.getStatus());
        verify(appMapper).insert(any(PointApplication.class));

        when(itemMapper.selectById("PAI1")).thenReturn(item("off"));
        assertThrows(BusinessException.class, () -> service.submit("T001", "M001", req()));
    }

    @Test
    void approveAddsPointsAndWritesLedger() {
        PointApplication app = pending();
        when(appMapper.selectById("PA0001")).thenReturn(app);
        Member m = member();
        when(memberMapper.selectById("M001")).thenReturn(m);

        BizDtos.PointApplyReviewReq req = new BizDtos.PointApplyReviewReq();
        req.setAction("approve"); req.setOperator("族长");
        PointApplication result = service.review("T001", "PA0001", req);

        assertEquals("approved", result.getStatus());
        assertEquals(15, m.getPoints());  // 10 + 5
        ArgumentCaptor<PointLedger> ledgerCaptor = ArgumentCaptor.forClass(PointLedger.class);
        verify(ledgerMapper).insert(ledgerCaptor.capture());
        assertEquals("apply", ledgerCaptor.getValue().getType());
        assertEquals(5, ledgerCaptor.getValue().getAmount());
        verify(memberMapper).updateById(m);
    }

    @Test
    void rejectDoesNotChangePoints() {
        PointApplication app = pending();
        when(appMapper.selectById("PA0001")).thenReturn(app);
        Member m = member();
        when(memberMapper.selectById("M001")).thenReturn(m);

        BizDtos.PointApplyReviewReq req = new BizDtos.PointApplyReviewReq();
        req.setAction("reject"); req.setOperator("族长");
        assertEquals("rejected", service.review("T001", "PA0001", req).getStatus());
        assertEquals(10, m.getPoints());
        verify(ledgerMapper, never()).insert(ArgumentCaptor.forClass(PointLedger.class).capture());
        verify(memberMapper, never()).updateById(ArgumentCaptor.forClass(Member.class).capture());
    }

    @Test
    void duplicateReviewIsRejected() {
        PointApplication app = pending();
        app.setStatus("approved");
        when(appMapper.selectById("PA0001")).thenReturn(app);
        BizDtos.PointApplyReviewReq req = new BizDtos.PointApplyReviewReq();
        req.setAction("approve");
        assertThrows(BusinessException.class, () -> service.review("T001", "PA0001", req));
    }

    @Test
    void itemValidation() {
        BizDtos.PointApplyItemReq req = new BizDtos.PointApplyItemReq();
        req.setName("测试"); req.setPoints(0);
        assertThrows(BusinessException.class, () -> service.saveItem("T001", null, req));
        req.setPoints(3);
        PointApplyItem saved = service.saveItem("T001", null, req);
        assertEquals("on", saved.getStatus());
        verify(itemMapper).insert(ArgumentCaptor.forClass(PointApplyItem.class).capture());
    }

    private Member member() {
        Member m = new Member();
        m.setId("M001"); m.setTenantId("T001"); m.setPoints(10); m.setNameDisplay("测试成员");
        return m;
    }

    private BizDtos.PointApplyReq req() {
        BizDtos.PointApplyReq req = new BizDtos.PointApplyReq();
        req.setItemId("PAI1"); req.setReason("本周全勤");
        return req;
    }
}
