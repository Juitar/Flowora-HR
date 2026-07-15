package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.MonthlyLockOperation;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.MonthlyLockOperationMapper;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceMonthlyLockServiceImpl;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceMonthlyLockServiceTests {
    private final MonthlySummaryMapper summaryMapper = mock(MonthlySummaryMapper.class);
    private final MonthlyLockOperationMapper operationMapper = mock(MonthlyLockOperationMapper.class);
    private final AttendanceSummaryRecalculationService recalculationService =
            mock(AttendanceSummaryRecalculationService.class);
    private final AttendanceMonthlyLockService service = new AttendanceMonthlyLockServiceImpl(
            summaryMapper, operationMapper, recalculationService);

    @Test
    void atomicallyLocksConfirmedSummaryForOwningSalaryBatch() {
        when(operationMapper.selectOne(any())).thenReturn(null);
        when(operationMapper.insertIgnore(any())).thenReturn(1);
        when(summaryMapper.selectOne(any())).thenReturn(summary("CONFIRMED", null));
        when(summaryMapper.lockConfirmed(anyLong(), anyLong(), any())).thenReturn(1);

        service.lock(7L, "2026-07", 99L, "req-lock");

        verify(summaryMapper).lockConfirmed(anyLong(), anyLong(), any());
        verify(operationMapper).insertIgnore(any(MonthlyLockOperation.class));
    }

    @Test
    void duplicateRequestIdDoesNotRepeatStateChange() {
        MonthlyLockOperation operation = new MonthlyLockOperation();
        operation.setRequestId("req-lock");
        operation.setEmployeeId(7L);
        operation.setSummaryMonth("2026-07");
        operation.setSalaryBatchId(99L);
        operation.setOperationType("LOCK");
        when(operationMapper.selectOne(any())).thenReturn(operation);

        service.lock(7L, "2026-07", 99L, "req-lock");

        verify(summaryMapper, never()).selectOne(any());
        verify(summaryMapper, never()).lockConfirmed(anyLong(), anyLong(), any());
    }

    @Test
    void rejectsLockOwnedByAnotherSalaryBatch() {
        when(operationMapper.selectOne(any())).thenReturn(null);
        when(summaryMapper.selectOne(any())).thenReturn(summary("LOCKED", 100L));

        assertThrows(BusinessException.class,
                () -> service.lock(7L, "2026-07", 99L, "req-lock"));

        verify(operationMapper, never()).insertIgnore(any());
    }

    @Test
    void onlyOwningBatchCanUnlock() {
        when(operationMapper.selectOne(any())).thenReturn(null);
        when(operationMapper.insertIgnore(any())).thenReturn(1);
        when(summaryMapper.selectOne(any())).thenReturn(summary("LOCKED", 99L));
        when(summaryMapper.unlockOwned(1L, 99L)).thenReturn(1);

        service.unlock(7L, "2026-07", 99L, "req-unlock");

        verify(summaryMapper).unlockOwned(1L, 99L);
        verify(recalculationService).processPending(7L, "2026-07");
    }

    @Test
    void cancellationUnlocksOnlyWhenTheBatchOwnsTheSummary() {
        when(operationMapper.selectOne(any())).thenReturn(null);
        when(operationMapper.insertIgnore(any())).thenReturn(1);
        when(summaryMapper.selectOne(any())).thenReturn(summary("LOCKED", 99L));
        when(summaryMapper.unlockOwned(1L, 99L)).thenReturn(1);

        service.unlockIfOwned(7L, "2026-07", 99L, "req-cancel-unlock");

        verify(summaryMapper).unlockOwned(1L, 99L);
        verify(recalculationService).processPending(7L, "2026-07");
    }

    @Test
    void cancellationDoesNotUnlockAnotherBatchOrRequireAnExistingSummary() {
        when(operationMapper.selectOne(any())).thenReturn(null);
        when(operationMapper.insertIgnore(any())).thenReturn(1);
        when(summaryMapper.selectOne(any())).thenReturn(summary("LOCKED", 100L))
                .thenReturn(null);

        service.unlockIfOwned(7L, "2026-07", 99L, "req-other-owner");
        service.unlockIfOwned(8L, "2026-07", 99L, "req-no-summary");

        verify(summaryMapper, never()).unlockOwned(anyLong(), anyLong());
        verify(recalculationService, never()).processPending(anyLong(), any());
    }

    private MonthlySummary summary(String status, Long owner) {
        MonthlySummary summary = new MonthlySummary();
        summary.setId(1L);
        summary.setEmployeeId(7L);
        summary.setSummaryMonth("2026-07");
        summary.setStatus(status);
        summary.setLockedBySalaryBatchId(owner);
        return summary;
    }
}
