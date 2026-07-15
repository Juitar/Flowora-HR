package com.flowora.hr.modules.salary.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryAccountMapper;
import com.flowora.hr.modules.salary.mapper.SalaryAdjustmentMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.mapper.SalaryCalculationAttemptMapper;
import com.flowora.hr.modules.salary.mapper.SalaryDetailMapper;
import com.flowora.hr.modules.salary.mapper.SalaryItemMapper;
import com.flowora.hr.modules.salary.service.impl.SalaryQueryServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
                mock(PayslipMapper.class));

        var page = service.items(7L, 1, 20, "ENABLED", "BASE");

        assertEquals(1, page.getTotal());
        assertEquals("BASE_SALARY", page.getRecords().getFirst().itemCode());
        assertEquals(new BigDecimal("8000.00"), page.getRecords().getFirst().defaultAmount());
    }
}
