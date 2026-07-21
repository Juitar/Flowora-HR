package com.flowora.hr.modules.attendance.dto;

public record AttendanceDepartureResult(Long employeeId, int closedMemberships,
                                        int cancelledFutureMemberships, boolean idempotentReplay) {
}
