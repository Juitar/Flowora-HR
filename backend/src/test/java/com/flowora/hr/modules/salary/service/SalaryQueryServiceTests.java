package com.flowora.hr.modules.salary.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryBatchMember;
import com.flowora.hr.modules.salary.entity.SalaryDetail;
import com.flowora.hr.modules.salary.entity.SalaryProfileSnapshot;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryAccountMapper;
import com.flowora.hr.modules.salary.mapper.SalaryAdjustmentMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.mapper.SalaryCalculationAttemptMapper;
import com.flowora.hr.modules.salary.mapper.SalaryDetailMapper;
import com.flowora.hr.modules.salary.mapper.SalaryItemMapper;
import com.flowora.hr.modules.salary.mapper.SalaryProfileSnapshotMapper;
import com.flowora.hr.modules.salary.service.impl.SalaryQueryServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SalaryQueryServiceTests {
    @Test
    void pagesItemsWithinRequestedAccount() {
        SalaryItemMapper itemMapper = mock(SalaryItemMapper.class);
        SalaryItem item = new SalaryItem();
        item.setId(11L);
        item.setAccountId(7L);
        item.setItemCode("BASE_SALARY");
        item.setItemName("基本工资");
        item.setItemType("EARNING");
        item.setDefaultAmount(new BigDecimal("8000.00"));
        item.setIsEditable(true);
        item.setSortOrder(10);
        item.setStatus("ENABLED");
        Page<SalaryItem> result = Page.of(1, 20, 1);
        result.setRecords(List.of(item));
        when(itemMapper.selectPage(any(Page.class), any())).thenReturn(result);

        SalaryQueryService service = new SalaryQueryServiceImpl(mock(SalaryAccountMapper.class),
                mock(SalaryBatchMapper.class), itemMapper, mock(SalaryAdjustmentMapper.class),
                mock(SalaryBatchMemberMapper.class),
                mock(SalaryDetailMapper.class), mock(SalaryCalculationAttemptMapper.class),
                mock(PayslipMapper.class), mock(SalaryProfileSnapshotMapper.class));

        var page = service.items(7L, 1, 20, "ENABLED", "BASE");

        assertEquals(1, page.getTotal());
        assertEquals("BASE_SALARY", page.getRecords().getFirst().itemCode());
        assertEquals(new BigDecimal("8000.00"), page.getRecords().getFirst().defaultAmount());
    }

    @Test
    void listsOnlyPublishedPayslipsForTheCurrentEmployeeContract() {
        PayslipMapper payslipMapper = mock(PayslipMapper.class);
        Payslip payslip = new Payslip();
        payslip.setId(20L);
        payslip.setEmployeeId(7L);
        payslip.setSalaryMonth("2026-07");
        payslip.setNetSalary(new BigDecimal("8000.00"));
        payslip.setPublishStatus("PUBLISHED");
        payslip.setFirstReadTime(LocalDateTime.of(2026, 7, 16, 10, 0));
        when(payslipMapper.selectList(any())).thenReturn(List.of(payslip));
        SalaryQueryService service = service(payslipMapper);

        var result = service.myPayslips(7L);

        assertEquals(1, result.size());
        assertEquals(20L, result.getFirst().id());
        assertEquals("PUBLISHED", result.getFirst().publishStatus());
    }

    @Test
    void rejectsMissingEmployeeContextForPayslipList() {
        assertThrows(BusinessException.class, () -> service(mock(PayslipMapper.class)).myPayslips(null));
    }

    @Test
    void aggregatesSalaryOverviewOnlyForAuthorizedEmployees() {
        SalaryBatchMemberMapper members = mock(SalaryBatchMemberMapper.class);
        SalaryBatchMapper batches = mock(SalaryBatchMapper.class);
        PayslipMapper payslips = mock(PayslipMapper.class);
        SalaryBatchMember member = new SalaryBatchMember();
        member.setBatchId(100L);
        member.setEmployeeId(7L);
        SalaryBatch batch = new SalaryBatch();
        batch.setId(100L);
        batch.setSalaryMonth("2026-07");
        batch.setStatus("CALCULATED");
        Payslip payslip = new Payslip();
        payslip.setBatchId(100L);
        payslip.setEmployeeId(7L);
        payslip.setSalaryMonth("2026-07");
        payslip.setGrossSalary(new BigDecimal("10000.00"));
        payslip.setDeductionAmount(new BigDecimal("1000.00"));
        payslip.setTaxAmount(new BigDecimal("300.00"));
        payslip.setNetSalary(new BigDecimal("8700.00"));
        when(members.selectList(any())).thenReturn(List.of(member));
        when(batches.selectList(any())).thenReturn(List.of(batch));
        when(payslips.selectList(any())).thenReturn(List.of(payslip));
        SalaryQueryService service = new SalaryQueryServiceImpl(mock(SalaryAccountMapper.class),
                batches, mock(SalaryItemMapper.class), mock(SalaryAdjustmentMapper.class), members,
                mock(SalaryDetailMapper.class), mock(SalaryCalculationAttemptMapper.class), payslips,
                mock(SalaryProfileSnapshotMapper.class));

        var result = service.overview("2026-07", List.of(7L));

        assertEquals(1, result.batchCount());
        assertEquals(1, result.employeeCount());
        assertEquals(new BigDecimal("8700.00"), result.totalNetSalary());
        assertEquals("CALCULATED", result.statusDistribution().getFirst().status());
    }

    @Test
    void overviewCompositionIncludesOnlyEarningItems() {
        SalaryBatchMemberMapper members = mock(SalaryBatchMemberMapper.class);
        SalaryBatchMapper batches = mock(SalaryBatchMapper.class);
        SalaryDetailMapper details = mock(SalaryDetailMapper.class);
        SalaryProfileSnapshotMapper snapshots = mock(SalaryProfileSnapshotMapper.class);
        SalaryItemMapper items = mock(SalaryItemMapper.class);
        SalaryBatchMember member = new SalaryBatchMember();
        member.setBatchId(100L); member.setEmployeeId(7L);
        SalaryBatch batch = new SalaryBatch();
        batch.setId(100L); batch.setSalaryMonth("2026-07"); batch.setStatus("CALCULATED");
        SalaryProfileSnapshot snapshot = new SalaryProfileSnapshot();
        snapshot.setBatchId(100L); snapshot.setEmployeeId(7L); snapshot.setAccountId(20L);
        when(members.selectList(any())).thenReturn(List.of(member));
        when(batches.selectList(any())).thenReturn(List.of(batch));
        when(details.selectList(any())).thenReturn(List.of(detail("BASE", "基本工资", "10000"),
                detail("SOCIAL", "社保扣款", "1000"), detail("TAX", "个人所得税", "300"),
                detail("NET_SALARY", "实发工资", "8700")));
        when(snapshots.selectList(any())).thenReturn(List.of(snapshot));
        when(items.selectList(any())).thenReturn(List.of(item("BASE", "基本工资", "EARNING"),
                item("SOCIAL", "社保扣款", "DEDUCTION"), item("TAX", "个人所得税", "TAX"),
                item("NET_SALARY", "实发工资", "NET")));
        SalaryQueryService service = new SalaryQueryServiceImpl(mock(SalaryAccountMapper.class), batches, items,
                mock(SalaryAdjustmentMapper.class), members, details, mock(SalaryCalculationAttemptMapper.class),
                mock(PayslipMapper.class), snapshots);

        var result = service.overview("2026-07", List.of(7L));

        assertEquals(1, result.itemComposition().size());
        assertEquals("基本工资", result.itemComposition().getFirst().itemName());
        assertEquals(new BigDecimal("10000"), result.itemComposition().getFirst().amount());
    }

    private SalaryQueryService service(PayslipMapper payslipMapper) {
        return new SalaryQueryServiceImpl(mock(SalaryAccountMapper.class),
                mock(SalaryBatchMapper.class), mock(SalaryItemMapper.class), mock(SalaryAdjustmentMapper.class),
                mock(SalaryBatchMemberMapper.class), mock(SalaryDetailMapper.class),
                mock(SalaryCalculationAttemptMapper.class), payslipMapper, mock(SalaryProfileSnapshotMapper.class));
    }

    private SalaryDetail detail(String code, String name, String amount) {
        SalaryDetail value = new SalaryDetail();
        value.setBatchId(100L); value.setEmployeeId(7L); value.setItemCode(code); value.setItemName(name);
        value.setAmount(new BigDecimal(amount));
        return value;
    }

    private SalaryItem item(String code, String name, String type) {
        SalaryItem value = new SalaryItem();
        value.setAccountId(20L); value.setItemCode(code); value.setItemName(name); value.setItemType(type);
        return value;
    }
}
