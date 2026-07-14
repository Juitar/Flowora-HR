package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.CheckinCommand;
import com.flowora.hr.modules.attendance.mapper.AttendanceRecordMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceCheckinServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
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
}
