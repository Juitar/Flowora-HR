package com.flowora.hr.modules.salary.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.dto.SalaryAccountCommand;
import com.flowora.hr.modules.salary.dto.SalaryItemCommand;
import com.flowora.hr.modules.salary.entity.SalaryAccount;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.mapper.SalaryAccountMapper;
import com.flowora.hr.modules.salary.mapper.SalaryItemMapper;
import com.flowora.hr.modules.salary.service.impl.SalaryConfigurationServiceImpl;
import com.flowora.hr.modules.salary.service.impl.SalaryFormulaEngineImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalaryConfigurationServiceTests {
    private final SalaryAccountMapper accountMapper = mock(SalaryAccountMapper.class);
    private final SalaryItemMapper itemMapper = mock(SalaryItemMapper.class);
    private final SalaryConfigurationService service = new SalaryConfigurationServiceImpl(accountMapper, itemMapper,
            new SalaryFormulaEngineImpl(), new ObjectMapper());

    @Test
    void serializesValidatedAccountScopeValues() {
        SalaryAccount account = service.createAccount(new SalaryAccountCommand("研发账套", null,
                "DEPT", List.of(10L, 11L), LocalDate.of(2026, 7, 1), "ENABLED", 1L));

        assertEquals("[10,11]", account.getScopeValues());
        verify(accountMapper).insert(account);
    }

    @Test
    void validatesFormulaBeforeSavingSalaryItem() {
        SalaryAccount account = new SalaryAccount();
        account.setId(1L);
        when(accountMapper.selectById(1L)).thenReturn(account);
        SalaryItem item = service.createItem(new SalaryItemCommand(1L, "BASE_PAY", "基本工资",
                "EARNING", "BASE_SALARY * PROBATION_RATIO", null,
                false, 1, "ENABLED"));

        assertEquals("BASE_PAY", item.getItemCode());
        verify(itemMapper).insert(item);
    }

    @Test
    void rejectsUnknownFormulaParameterOrAmbiguousFormulaSource() {
        SalaryAccount account = new SalaryAccount();
        account.setId(1L);
        when(accountMapper.selectById(1L)).thenReturn(account);

        assertThrows(BusinessException.class, () -> service.createItem(new SalaryItemCommand(1L,
                "BAD", "非法", "EARNING", "SYSTEM_EXEC + 1", null,
                false, 1, "ENABLED")));
        assertThrows(BusinessException.class, () -> service.createItem(new SalaryItemCommand(1L,
                "DOUBLE", "重复来源", "EARNING", "BASE_SALARY", BigDecimal.ONE,
                false, 1, "ENABLED")));
        verify(itemMapper, never()).insert(any(SalaryItem.class));
    }

    @Test
    void acceptsOnlySystemGeneratedConfigurationForTaxAndNetItems() {
        SalaryAccount account = new SalaryAccount();
        account.setId(1L);
        when(accountMapper.selectById(1L)).thenReturn(account);

        SalaryItem tax = service.createItem(new SalaryItemCommand(1L, "TAX", "个税", "TAX",
                null, null, false, 90, "ENABLED"));
        assertEquals("TAX", tax.getItemType());
        assertThrows(BusinessException.class, () -> service.createItem(new SalaryItemCommand(1L,
                "NET", "实发", "NET", "BASE_SALARY", null, false, 100, "ENABLED")));
    }
}
