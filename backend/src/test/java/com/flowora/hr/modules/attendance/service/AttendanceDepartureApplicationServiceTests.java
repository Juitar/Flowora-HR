package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.dto.AttendanceDepartureCommand;
import com.flowora.hr.modules.attendance.entity.AttendanceGroupMember;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMemberMapper;
import com.flowora.hr.modules.attendance.service.impl.AttendanceDepartureApplicationServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceDepartureApplicationServiceTests {
    @Test
    void closesCurrentMembershipAndCancelsFutureMembership() {
        AttendanceGroupMemberMapper mapper = mock(AttendanceGroupMemberMapper.class);
        AttendanceGroupMember current = membership(1L, LocalDate.of(2026, 1, 1), null);
        AttendanceGroupMember future = membership(2L, LocalDate.of(2026, 8, 1), null);
        when(mapper.selectList(any())).thenReturn(List.of(current, future));
        when(mapper.updateById(any(AttendanceGroupMember.class))).thenReturn(1);
        AttendanceDepartureApplicationService service = new AttendanceDepartureApplicationServiceImpl(mapper);

        var result = service.removeFromAttendanceGroups(new AttendanceDepartureCommand(
                3001L, LocalDate.of(2026, 7, 31), "departure-3001-attendance"));

        assertThat(current.getEffectiveEndDate()).isEqualTo(LocalDate.of(2026, 7, 31));
        assertThat(future.getIsDeleted()).isEqualTo(1);
        assertThat(result.closedMemberships()).isEqualTo(1);
        assertThat(result.cancelledFutureMemberships()).isEqualTo(1);
        assertThat(result.idempotentReplay()).isFalse();
        verify(mapper).updateById(current);
        verify(mapper).updateById(future);
    }

    @Test
    void returnsIdempotentReplayWhenMembershipAlreadyEndsOnDepartureDate() {
        AttendanceGroupMemberMapper mapper = mock(AttendanceGroupMemberMapper.class);
        AttendanceGroupMember existing = membership(1L, LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 7, 31));
        when(mapper.selectList(any())).thenReturn(List.of(existing));
        AttendanceDepartureApplicationService service = new AttendanceDepartureApplicationServiceImpl(mapper);

        var result = service.removeFromAttendanceGroups(new AttendanceDepartureCommand(
                3001L, LocalDate.of(2026, 7, 31), "departure-3001-attendance"));

        assertThat(result.idempotentReplay()).isTrue();
        assertThat(result.closedMemberships()).isZero();
        assertThat(result.cancelledFutureMemberships()).isZero();
    }

    private AttendanceGroupMember membership(Long id, LocalDate start, LocalDate end) {
        AttendanceGroupMember membership = new AttendanceGroupMember();
        membership.setId(id);
        membership.setGroupId(10L);
        membership.setEmployeeId(3001L);
        membership.setEffectiveStartDate(start);
        membership.setEffectiveEndDate(end);
        membership.setIsDeleted(0);
        return membership;
    }
}
