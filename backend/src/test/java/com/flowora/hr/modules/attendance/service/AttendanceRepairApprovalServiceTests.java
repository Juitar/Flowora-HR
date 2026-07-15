package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.entity.AttendanceRecord;
import com.flowora.hr.modules.attendance.entity.RepairRequest;
import com.flowora.hr.modules.attendance.mapper.AttendanceRecordMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceRepairApprovalServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceRepairApprovalServiceTests {
    private final AttendanceRecordMapper recordMapper = mock(AttendanceRecordMapper.class);
    private final AttendanceSummaryRecalculationService recalculationService =
            mock(AttendanceSummaryRecalculationService.class);
    private final AttendanceRepairApprovalService service = new AttendanceRepairApprovalServiceImpl(
            recordMapper, recalculationService);

    @Test
    void createsRepairedRecordAndRecalculatesSummaries() {
        RepairRequest request = request();
        when(recordMapper.selectOne(any())).thenReturn(null);

        service.applyApprovedRepair(request);

        verify(recordMapper).insert(any(AttendanceRecord.class));
        verify(recalculationService).recalculateOrPend(any(), any(), any(),
                any(), any(), any());
    }

    @Test
    void updatesExistingRecordIdempotently() {
        AttendanceRecord record = new AttendanceRecord();
        record.setId(8L);
        when(recordMapper.selectOne(any())).thenReturn(record);

        service.applyApprovedRepair(request());

        assertEquals("REPAIRED", record.getStatus());
        verify(recordMapper).updateById(record);
    }

    @Test
    private RepairRequest request() {
        RepairRequest request = new RepairRequest();
        request.setEmployeeId(7L);
        request.setWorkDate(LocalDate.of(2026, 7, 14));
        request.setCheckType("ON_DUTY");
        request.setRepairTime(LocalDateTime.of(2026, 7, 14, 9, 0));
        return request;
    }
}
