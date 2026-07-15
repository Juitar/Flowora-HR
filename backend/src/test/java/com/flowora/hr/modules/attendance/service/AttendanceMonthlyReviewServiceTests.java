package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceMonthlyReviewServiceImpl;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AttendanceMonthlyReviewServiceTests {
    @Test
    void movesGeneratedToReviewingOnSubmit() {
        MonthlySummaryMapper mapper = mock(MonthlySummaryMapper.class);
        MonthlySummary summary = new MonthlySummary();
        summary.setStatus("GENERATED");
        when(mapper.selectById(1L)).thenReturn(summary);

        MonthlySummary result = new AttendanceMonthlyReviewServiceImpl(mapper).review(1L, "SUBMIT", 5L);
        assertEquals("REVIEWING", result.getStatus());
    }

    @Test
    void rejectsChangesToLockedSummary() {
        MonthlySummaryMapper mapper = mock(MonthlySummaryMapper.class);
        MonthlySummary summary = new MonthlySummary();
        summary.setStatus("LOCKED");
        when(mapper.selectById(1L)).thenReturn(summary);

        assertThrows(BusinessException.class,
                () -> new AttendanceMonthlyReviewServiceImpl(mapper).review(1L, "CONFIRM", 5L));
    }
}
