package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.attendance.entity.AttendanceGroup;
import com.flowora.hr.modules.attendance.entity.EmployeeShiftCalendar;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMapper;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMemberMapper;
import com.flowora.hr.modules.attendance.mapper.EmployeeShiftCalendarMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceRuleResolverImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AttendanceRuleResolverTests {
    @Test
    void scheduledShiftTakesPrecedenceOverMemberSnapshot() {
        EmployeeShiftCalendarMapper shifts = mock(EmployeeShiftCalendarMapper.class);
        AttendanceGroupMemberMapper members = mock(AttendanceGroupMemberMapper.class);
        AttendanceGroupMapper groups = mock(AttendanceGroupMapper.class);
        EmployeeShiftCalendar shift = new EmployeeShiftCalendar();
        shift.setAttendanceGroupId(3L);
        shift.setShiftType("FIXED");
        shift.setOnDutyTime(LocalTime.of(10, 0));
        shift.setOffDutyTime(LocalTime.of(19, 0));
        when(shifts.selectOne(any(LambdaQueryWrapper.class))).thenReturn(shift);
        AttendanceGroup group = new AttendanceGroup();
        group.setStatus("ENABLED");
        group.setLateThresholdMinutes(15);
        group.setEarlyLeaveThresholdMinutes(15);
        when(groups.selectById(3L)).thenReturn(group);

        AttendanceRuleResolver.AttendanceRule result = new AttendanceRuleResolverImpl(shifts, members, groups)
                .resolve(8L, LocalDate.of(2026, 7, 14));

        assertEquals(LocalTime.of(10, 0), result.onDutyTime());
        assertEquals(LocalTime.of(19, 0), result.offDutyTime());
    }
}
