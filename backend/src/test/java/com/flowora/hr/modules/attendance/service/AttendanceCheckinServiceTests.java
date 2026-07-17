package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.CheckinCommand;
import com.flowora.hr.modules.attendance.mapper.AttendanceRecordMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceCheckinServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AttendanceCheckinServiceTests {
    @Test
    void fieldEmployeeDoesNotCreatePunchRecord() {
        AttendanceRecordMapper records = mock(AttendanceRecordMapper.class);
        WorkCalendarQueryService calendar = mock(WorkCalendarQueryService.class);
        AttendanceRuleResolver resolver = mock(AttendanceRuleResolver.class);
        AttendanceGeoFenceService geoFence = mock(AttendanceGeoFenceService.class);
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        when(calendar.isWorkday(any())).thenReturn(true);
        when(resolver.resolve(any(), any())).thenReturn(new AttendanceRuleResolver.AttendanceRule(
                1L, "FIELD", null, null, null, null, null, 15, 15, false));
        CheckinCommand command = new CheckinCommand();
        command.setCheckType("ON_DUTY");
        command.setDeviceId("device-1");
        command.setLongitude(BigDecimal.ZERO);
        command.setLatitude(BigDecimal.ZERO);

        var result = new AttendanceCheckinServiceImpl(records, calendar, resolver, geoFence, redis)
                .checkin(1L, command);

        assertFalse(result.isCheckRequired());
    }

    @Test
    void returnsOffDutyAsNextActionAfterOnDutyRecord() {
        AttendanceRecordMapper records = mock(AttendanceRecordMapper.class);
        WorkCalendarQueryService calendar = mock(WorkCalendarQueryService.class);
        AttendanceRuleResolver resolver = mock(AttendanceRuleResolver.class);
        when(calendar.isWorkday(any())).thenReturn(true);
        when(resolver.resolve(any(), any())).thenReturn(new AttendanceRuleResolver.AttendanceRule(
                1L, "FIXED", null, null, null, null, null, 15, 15, false));
        com.flowora.hr.modules.attendance.entity.AttendanceRecord onDuty =
                new com.flowora.hr.modules.attendance.entity.AttendanceRecord();
        onDuty.setId(10L);
        onDuty.setCheckType("ON_DUTY");
        onDuty.setCheckTime(LocalDateTime.now().minusHours(8));
        onDuty.setStatus("NORMAL");
        when(records.selectList(any())).thenReturn(List.of(onDuty));

        var result = service(records, calendar, resolver).todayStatus(1L);

        assertEquals("OFF_DUTY", result.nextAction());
        assertEquals("10", String.valueOf(result.onDuty().recordId()));
        assertNull(result.offDuty());
    }

    @Test
    void returnsCompletedAfterBothRecordsExist() {
        AttendanceRecordMapper records = mock(AttendanceRecordMapper.class);
        WorkCalendarQueryService calendar = mock(WorkCalendarQueryService.class);
        AttendanceRuleResolver resolver = mock(AttendanceRuleResolver.class);
        when(calendar.isWorkday(any())).thenReturn(true);
        when(resolver.resolve(any(), any())).thenReturn(new AttendanceRuleResolver.AttendanceRule(
                1L, "FIXED", null, null, null, null, null, 15, 15, false));
        com.flowora.hr.modules.attendance.entity.AttendanceRecord onDuty = record("ON_DUTY", 10L);
        com.flowora.hr.modules.attendance.entity.AttendanceRecord offDuty = record("OFF_DUTY", 11L);
        when(records.selectList(any())).thenReturn(List.of(onDuty, offDuty));

        assertEquals("COMPLETED", service(records, calendar, resolver).todayStatus(1L).nextAction());
    }

    @Test
    void returnsOnDutyWhenTodayHasNoRecords() {
        AttendanceRecordMapper records = mock(AttendanceRecordMapper.class);
        WorkCalendarQueryService calendar = mock(WorkCalendarQueryService.class);
        AttendanceRuleResolver resolver = mock(AttendanceRuleResolver.class);
        when(calendar.isWorkday(any())).thenReturn(true);
        when(resolver.resolve(any(), any())).thenReturn(new AttendanceRuleResolver.AttendanceRule(
                1L, "FIXED", null, null, null, null, null, 15, 15, false));
        when(records.selectList(any())).thenReturn(List.of());

        var status = service(records, calendar, resolver).todayStatus(1L);

        assertEquals("ON_DUTY", status.nextAction());
        assertNull(status.onDuty());
        assertNull(status.offDuty());
    }

    @Test
    void returnsNoActionOnNonWorkday() {
        AttendanceRecordMapper records = mock(AttendanceRecordMapper.class);
        WorkCalendarQueryService calendar = mock(WorkCalendarQueryService.class);
        when(calendar.isWorkday(any())).thenReturn(false);

        var status = service(records, calendar, mock(AttendanceRuleResolver.class)).todayStatus(1L);

        assertFalse(status.checkRequired());
        assertEquals("NON_WORKDAY", status.reason());
        assertEquals("NONE", status.nextAction());
    }

    private AttendanceCheckinServiceImpl service(AttendanceRecordMapper records,
                                                  WorkCalendarQueryService calendar,
                                                  AttendanceRuleResolver resolver) {
        return new AttendanceCheckinServiceImpl(records, calendar, resolver,
                mock(AttendanceGeoFenceService.class), mock(StringRedisTemplate.class));
    }

    private com.flowora.hr.modules.attendance.entity.AttendanceRecord record(String type, long id) {
        com.flowora.hr.modules.attendance.entity.AttendanceRecord record =
                new com.flowora.hr.modules.attendance.entity.AttendanceRecord();
        record.setId(id);
        record.setCheckType(type);
        record.setCheckTime(LocalDateTime.now());
        record.setStatus("NORMAL");
        return record;
    }
}
