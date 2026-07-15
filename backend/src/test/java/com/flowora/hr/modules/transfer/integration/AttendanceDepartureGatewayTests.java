package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.attendance.dto.AttendanceDepartureCommand;
import com.flowora.hr.modules.attendance.dto.AttendanceDepartureResult;
import com.flowora.hr.modules.attendance.service.AttendanceDepartureApplicationService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceDepartureGatewayTests {
    @Test
    void mapsDepartureToTheAttendancePublicService() {
        AttendanceDepartureApplicationService departures = mock(AttendanceDepartureApplicationService.class);
        LocalDate effectiveEndDate = LocalDate.of(2026, 7, 31);
        when(departures.removeFromAttendanceGroups(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new AttendanceDepartureResult(3001L, 1, 0, false));
        AttendanceDepartureGateway gateway = new AttendanceDepartureGateway(departures);

        gateway.removeEmployee(3001L, effectiveEndDate, "departure-3001-attendance");

        ArgumentCaptor<AttendanceDepartureCommand> command =
                ArgumentCaptor.forClass(AttendanceDepartureCommand.class);
        verify(departures).removeFromAttendanceGroups(command.capture());
        assertThat(command.getValue()).isEqualTo(new AttendanceDepartureCommand(
                3001L, effectiveEndDate, "departure-3001-attendance"));
    }
}
