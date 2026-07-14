package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.DailySummaryMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.mapper.OvertimeRequestMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceMonthlySummaryServiceImpl;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AttendanceMonthlySummaryServiceTests {
    @Test
    void rejectsRegenerationOfLockedSummary() {
        DailySummaryMapper dailyMapper = mock(DailySummaryMapper.class);
        MonthlySummaryMapper monthlyMapper = mock(MonthlySummaryMapper.class);
        WorkCalendarQueryService calendar = mock(WorkCalendarQueryService.class);
        MonthlySummary locked = new MonthlySummary();
        locked.setStatus("LOCKED");
        when(monthlyMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(locked);

        AttendanceMonthlySummaryService service = new AttendanceMonthlySummaryServiceImpl(dailyMapper, monthlyMapper,
                mock(LeaveRequestMapper.class), mock(OvertimeRequestMapper.class), calendar,
                new AttendanceDurationAllocator(), new AttendanceLeavePayPolicy());
        assertThrows(BusinessException.class, () -> service.generate(9L, "2026-07"));
    }
}
