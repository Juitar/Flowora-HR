package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.entity.LeaveRequest;
import com.flowora.hr.modules.attendance.event.AttendanceApprovalCompletedEvent;
import com.flowora.hr.modules.attendance.mapper.AttendanceCallbackEventConsumptionMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.OvertimeRequestMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceLeaveOvertimeApprovalEventHandlerImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceLeaveOvertimeApprovalEventHandlerTests {
    @Test
    void approvesFrozenLeaveAndRecalculatesOrPendsExactlyOnce() {
        AttendanceCallbackEventConsumptionMapper consumption = mock(AttendanceCallbackEventConsumptionMapper.class);
        LeaveRequestMapper leaveMapper = mock(LeaveRequestMapper.class);
        LeaveBalanceService balance = mock(LeaveBalanceService.class);
        AttendanceSummaryRecalculationService recalculation = mock(AttendanceSummaryRecalculationService.class);
        LeaveRequest request = new LeaveRequest();
        request.setId(9L); request.setEmployeeId(7L); request.setLeaveType("ANNUAL");
        request.setStartTime(LocalDateTime.of(2026, 7, 20, 9, 0));
        request.setEndTime(LocalDateTime.of(2026, 7, 20, 18, 0));
        request.setDurationHours(new BigDecimal("8.00")); request.setBusinessCode("LEAVE-9");
        request.setProcessInstanceId(99L); request.setApprovalStatus("APPROVING");
        when(consumption.selectCount(any())).thenReturn(0L);
        when(leaveMapper.selectById(9L)).thenReturn(request);
        when(leaveMapper.updateById(request)).thenReturn(1);
        AttendanceLeaveOvertimeApprovalEventHandler handler = new AttendanceLeaveOvertimeApprovalEventHandlerImpl(
                consumption, leaveMapper, mock(OvertimeRequestMapper.class), balance, recalculation);
        var event = new AttendanceApprovalCompletedEvent("evt-1", 99L, "LEAVE_APPROVAL", "ATTENDANCE",
                9L, "LEAVE-9", "APPROVED", "attendanceLeaveCallback", LocalDateTime.now());

        assertTrue(handler.handle(event));
        assertEquals("APPROVED", request.getApprovalStatus());
        verify(balance).approveFrozen(7L, "ANNUAL", 2026, new BigDecimal("8.00"));
        verify(recalculation).recalculateOrPend("evt-1", "LEAVE", 9L, 7L,
                request.getStartTime().toLocalDate(), request.getEndTime().toLocalDate());
    }
}
