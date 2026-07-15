package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.attendance.dto.AttendanceDepartureCommand;
import com.flowora.hr.modules.attendance.service.AttendanceDepartureApplicationService;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class AttendanceDepartureGateway implements AttendanceLifecycleGateway {
    private final AttendanceDepartureApplicationService departures;

    public AttendanceDepartureGateway(AttendanceDepartureApplicationService departures) {
        this.departures = departures;
    }

    @Override
    public void removeEmployee(Long employeeId, LocalDate effectiveEndDate, String requestId) {
        departures.removeFromAttendanceGroups(
                new AttendanceDepartureCommand(employeeId, effectiveEndDate, requestId));
    }
}
