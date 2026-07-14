package com.flowora.hr.modules.attendance.service;

import java.time.LocalDate;
import java.time.LocalTime;

public interface AttendanceRuleResolver {
    AttendanceRule resolve(Long employeeId, LocalDate workDate);

    record AttendanceRule(Long groupId, String workType, LocalTime onDutyTime, LocalTime offDutyTime,
                          LocalTime checkinStartTime, LocalTime checkoutEndTime,
                          Integer flexibleMinutes, Integer lateThresholdMinutes,
                          Integer earlyLeaveThresholdMinutes, boolean needGps) {
        public boolean isField() {
            return "FIELD".equals(workType);
        }
    }
}
