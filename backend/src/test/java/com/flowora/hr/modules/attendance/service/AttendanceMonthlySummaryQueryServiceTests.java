package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummaryQuery;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceMonthlySummaryQueryServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceMonthlySummaryQueryServiceTests {
    @Test
    void returnsOnlyTheContractFieldsFromConfirmedSource() {
        MonthlySummaryMapper mapper = mock(MonthlySummaryMapper.class);
        MonthlySummary summary = new MonthlySummary();
        summary.setEmployeeId(7L);
        summary.setSummaryMonth("2026-07");
        summary.setStatus("CONFIRMED");
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(summary));

        ConfirmedMonthlySummaryQuery query = new ConfirmedMonthlySummaryQuery();
        query.setEmployeeIds(List.of(7L));
        query.setSummaryMonth("2026-07");

        var result = new AttendanceMonthlySummaryQueryServiceImpl(mapper).queryConfirmed(query);

        assertEquals(1, result.size());
        assertEquals(7L, result.getFirst().getEmployeeId());
        assertEquals("CONFIRMED", result.getFirst().getStatus());
        verify(mapper).selectList(any(LambdaQueryWrapper.class));
    }

    @Test
    void rejectsDuplicateEmployeesBeforeQueryingTheDatabase() {
        ConfirmedMonthlySummaryQuery query = new ConfirmedMonthlySummaryQuery();
        query.setEmployeeIds(List.of(7L, 7L));
        query.setSummaryMonth("2026-07");

        assertThrows(BusinessException.class,
                () -> new AttendanceMonthlySummaryQueryServiceImpl(mock(MonthlySummaryMapper.class))
                        .queryConfirmed(query));
    }
}
