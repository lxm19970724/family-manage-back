package com.ninja.family.service;

import com.ninja.family.common.BusinessException;
import com.ninja.family.dto.BizDtos;
import com.ninja.family.entity.Member;
import com.ninja.family.entity.PointDeductItem;
import com.ninja.family.entity.PointDeduction;
import com.ninja.family.entity.PointLedger;
import com.ninja.family.mapper.FamilyUserMapper;
import com.ninja.family.mapper.MemberMapper;
import com.ninja.family.mapper.PointDeductItemMapper;
import com.ninja.family.mapper.PointDeductionMapper;
import com.ninja.family.mapper.PointLedgerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 减分项配置 + 管理员扣分 + 成员申诉 + 审批返还。 */
class PointDeductTest {

    private PointDeductService service;
    private PointDeductItemMapper itemMapper;
    private PointDeductionMapper recordMapper;
    private MemberMapper memberMapper;
    private PointLedgerMapper ledgerMapper;

    @BeforeEach
    void setUp() {
        itemMapper = mock(PointDeductItemMapper.class);
        recordMapper = mock(PointDeductionMapper.class);
        memberMapper = mock(MemberMapper.class);
        ledgerMapper = mock(PointLedgerMapper.class);
        service = new PointDeductService(itemMapper, memberMapper, ledgerMapper,
                mock(FamilyUserMapper.class), mock(PlatformAccountService.class), new IdGenerator());
        ReflectionTestUtils.setField(service, "baseMapper", recordMapper);
    }

    private PointDeductItem item(String status) {
        PointDeductItem item = new PointDeductItem();
        item.setId("PDI1"); item.setTenantId("T001"); item.setName("迟到");
        item.setPoints(5); item.setStatus(status);
        return item;
    }

    private Member member() {
        Member m = new Member();
        m.setId("M001"); m.setTenantId("T001"); m.setPoints(10); m.setNameDisplay("测试成员");
        return m;
    }

    private PointDeduction active() {
        PointDeduction r = new PointDeduction();
        r.setId("PD0001"); r.setTenantId("T001"); r.setMemberId("M001");
        r.setItemName("迟到"); r.setPoints(5); r.setStatus("active");
        return r;
    }

    @Test
    void itemValidation() {
        BizDtos.PointDeductItemReq req = new BizDtos.PointDeductItemReq();
        req.setName("测试"); req.setPoints(0);
        assertThrows(BusinessException.class, () -> service.saveItem("T001", null, req));
        req.setPoints(3);
        assertEquals("on", service.saveItem("T001", null, req).getStatus());
        verify(itemMapper).insert(any(PointDeductItem.class));
    }

    @Test
    void deductImmediatelyDeductsPointsAndWritesNegativeLedger() {
        when(itemMapper.selectById("PDI1")).thenReturn(item("on"));
        Member m = member();
        when(memberMapper.selectById("M001")).thenReturn(m);

        BizDtos.PointDeductReq req = new BizDtos.PointDeductReq();
        req.setMemberId("M001"); req.setItemId("PDI1"); req.setReason("周一迟到"); req.setOperator("族长");
        PointDeduction record = service.deduct("T001", req);

        assertEquals("active", record.getStatus());
        assertEquals(5, record.getPoints());
        assertEquals(5, m.getPoints()); // 10 - 5
        verify(recordMapper).insert(any(PointDeduction.class));
        verify(memberMapper).updateById(m);
        ArgumentCaptor<PointLedger> captor = ArgumentCaptor.forClass(PointLedger.class);
        verify(ledgerMapper).insert(captor.capture());
        assertEquals("deduct", captor.getValue().getType());
        assertEquals(-5, captor.getValue().getAmount());
    }

    @Test
    void disabledItemCannotBeUsed() {
        when(itemMapper.selectById("PDI1")).thenReturn(item("off"));
        BizDtos.PointDeductReq req = new BizDtos.PointDeductReq();
        req.setMemberId("M001"); req.setItemId("PDI1");
        assertThrows(BusinessException.class, () -> service.deduct("T001", req));
    }

    @Test
    void appealOnlyForOwnRecord() {
        PointDeduction record = active();
        when(recordMapper.selectById("PD0001")).thenReturn(record);
        BizDtos.PointAppealReq req = new BizDtos.PointAppealReq();
        req.setReason("已请假");

        assertThrows(BusinessException.class, () -> service.appeal("T001", "M002", "PD0001", req));
        assertEquals("appealed", service.appeal("T001", "M001", "PD0001", req).getStatus());
        assertEquals("已请假", record.getAppealReason());
    }

    @Test
    void approveAppealRestoresPointsAndWritesPositiveLedger() {
        PointDeduction record = active();
        record.setStatus("appealed");
        when(recordMapper.selectById("PD0001")).thenReturn(record);
        Member m = member();
        m.setPoints(5);
        when(memberMapper.selectById("M001")).thenReturn(m);

        BizDtos.PointAppealReviewReq req = new BizDtos.PointAppealReviewReq();
        req.setAction("approve"); req.setOperator("族长"); req.setNote("情况属实");
        PointDeduction result = service.reviewAppeal("T001", "PD0001", req);

        assertEquals("revoked", result.getStatus());
        assertEquals(10, m.getPoints()); // 5 + 5
        ArgumentCaptor<PointLedger> captor = ArgumentCaptor.forClass(PointLedger.class);
        verify(ledgerMapper).insert(captor.capture());
        assertEquals("appeal", captor.getValue().getType());
        assertEquals(5, captor.getValue().getAmount());
    }

    @Test
    void rejectAppealKeepsDeduction() {
        PointDeduction record = active();
        record.setStatus("appealed");
        when(recordMapper.selectById("PD0001")).thenReturn(record);
        Member m = member();
        when(memberMapper.selectById("M001")).thenReturn(m);

        BizDtos.PointAppealReviewReq req = new BizDtos.PointAppealReviewReq();
        req.setAction("reject"); req.setOperator("族长");
        assertEquals("rejected", service.reviewAppeal("T001", "PD0001", req).getStatus());
        assertEquals(10, m.getPoints());
        verify(ledgerMapper, never()).insert(any(PointLedger.class));
        verify(memberMapper, never()).updateById(any(Member.class));
    }

    @Test
    void duplicateReviewIsRejected() {
        PointDeduction record = active();
        when(recordMapper.selectById("PD0001")).thenReturn(record);
        BizDtos.PointAppealReviewReq req = new BizDtos.PointAppealReviewReq();
        req.setAction("approve");
        assertThrows(BusinessException.class, () -> service.reviewAppeal("T001", "PD0001", req));
    }
}
