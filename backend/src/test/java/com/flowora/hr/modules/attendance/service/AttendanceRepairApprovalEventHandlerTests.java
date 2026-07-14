package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.AttendanceCallbackEventConsumption;
import com.flowora.hr.modules.attendance.entity.RepairRequest;
import com.flowora.hr.modules.attendance.event.AttendanceApprovalCompletedEvent;
import com.flowora.hr.modules.attendance.mapper.AttendanceCallbackEventConsumptionMapper;
import com.flowora.hr.modules.attendance.mapper.RepairRequestMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceRepairApprovalEventHandlerImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceRepairApprovalEventHandlerTests {
    private final AttendanceCallbackEventConsumptionMapper consumptionMapper =
            mock(AttendanceCallbackEventConsumptionMapper.class);
    private final RepairRequestMapper requestMapper = mock(RepairRequestMapper.class);
    private final AttendanceRepairApprovalService repairService = mock(AttendanceRepairApprovalService.class);
    private final AttendanceRepairApprovalEventHandler handler = new AttendanceRepairApprovalEventHandlerImpl(
            consumptionMapper, requestMapper, repairService);

    @Test
    void consumesApprovedEventExactlyOnceAndAppliesRepair() {
        RepairRequest request = request();
        when(consumptionMapper.selectCount(any())).thenReturn(0L);
        when(requestMapper.selectById(9L)).thenReturn(request);
        when(requestMapper.updateById(request)).thenReturn(1);

        assertTrue(handler.handle(event("APPROVED")));

        assertEquals("APPROVED", request.getApprovalStatus());
        verify(consumptionMapper).insert(any(AttendanceCallbackEventConsumption.class));
        verify(repairService).applyApprovedRepair(request, "evt-1");
    }

    @Test
    void duplicateEventReturnsWithoutRepeatingSideEffects() {
        when(consumptionMapper.selectCount(any())).thenReturn(1L);

        assertFalse(handler.handle(event("APPROVED")));

        verify(requestMapper, never()).selectById(any());
        verify(repairService, never()).applyApprovedRepair(any(), any());
    }

    @Test
    void preservesDistinctCanceledStatusAndRejectsMismatchedEnvelope() {
        RepairRequest request = request();
        when(consumptionMapper.selectCount(any())).thenReturn(0L);
        when(requestMapper.selectById(9L)).thenReturn(request);
        when(requestMapper.updateById(request)).thenReturn(1);

        handler.handle(event("CANCELLED"));
        assertEquals("CANCELED", request.getApprovalStatus());
        verify(repairService, never()).applyApprovedRepair(any(), any());

        var invalid = new AttendanceApprovalCompletedEvent("evt-2", 3L, "LEAVE_APPROVAL",
                "ATTENDANCE", 9L, "REPAIR-9", "APPROVED", "attendanceRepairCallback",
                LocalDateTime.now());
        assertThrows(BusinessException.class, () -> handler.handle(invalid));
    }

    private RepairRequest request() {
        RepairRequest request = new RepairRequest();
        request.setId(9L);
        request.setBusinessCode("REPAIR-9");
        request.setProcessInstanceId(3L);
        request.setApprovalStatus("APPROVING");
        return request;
    }

    private AttendanceApprovalCompletedEvent event(String result) {
        return new AttendanceApprovalCompletedEvent("evt-1", 3L, "CHECKIN_FIX_APPROVAL",
                "ATTENDANCE", 9L, "REPAIR-9", result, "attendanceRepairCallback",
                LocalDateTime.of(2026, 7, 14, 17, 0));
    }
}
