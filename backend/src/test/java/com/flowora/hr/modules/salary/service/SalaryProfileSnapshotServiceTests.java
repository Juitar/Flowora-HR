package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.entity.SalaryProfileSnapshot;
import com.flowora.hr.modules.salary.integration.EmployeeSalaryProfileSource;
import com.flowora.hr.modules.salary.mapper.SalaryProfileSnapshotMapper;
import com.flowora.hr.modules.salary.service.impl.SalaryProfileSnapshotServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class SalaryProfileSnapshotServiceTests {
    private final SalaryProfileSnapshotMapper mapper = mock(SalaryProfileSnapshotMapper.class);
    private final SalaryProfileSnapshotService service = new SalaryProfileSnapshotServiceImpl(mapper);

    @Test
    void persistsExactValuesUsedForCalculation() {
        var snapshots = service.replace(1L, List.of(7L), YearMonth.of(2026, 7), List.of(profile(7L, true)));

        assertEquals(1, snapshots.size());
        assertEquals(new BigDecimal("10000"), snapshots.getFirst().getBaseSalary());
        assertEquals(new BigDecimal("0.90"), snapshots.getFirst().getProbationRatio());
        verify(mapper).delete(any());
        verify(mapper).insert(any(SalaryProfileSnapshot.class));
    }

    @Test
    void rejectsMissingOrDuplicateProfilesBeforeReplacingSnapshot() {
        assertThrows(BusinessException.class, () -> service.replace(1L, List.of(7L),
                YearMonth.of(2026, 7), List.of(profile(7L, false))));
        assertThrows(BusinessException.class, () -> service.replace(1L, List.of(7L),
                YearMonth.of(2026, 7), List.of(profile(7L, true), profile(7L, true))));
        verify(mapper, times(0)).delete(any());
    }

    @Test
    void rejectsProfileOutsideSalaryMonthOrRatioRange() {
        var source = new EmployeeSalaryProfileSource(7L, true, null, 2L,
                new BigDecimal("10000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("0.70"), new BigDecimal("10000"), new BigDecimal("0.1"),
                new BigDecimal("10000"), new BigDecimal("0.1"),
                LocalDate.of(2026, 8, 1), null);

        assertThrows(BusinessException.class, () -> service.replace(1L, List.of(7L),
                YearMonth.of(2026, 7), List.of(source)));
    }

    private EmployeeSalaryProfileSource profile(Long employeeId, boolean found) {
        return new EmployeeSalaryProfileSource(employeeId, found, found ? null : "NOT_FOUND", 2L,
                new BigDecimal("10000"), new BigDecimal("1000"), new BigDecimal("500"),
                new BigDecimal("0.90"), new BigDecimal("10000"), new BigDecimal("0.1"),
                new BigDecimal("10000"), new BigDecimal("0.1"),
                LocalDate.of(2026, 1, 1), null);
    }
}
