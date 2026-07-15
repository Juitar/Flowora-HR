package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class AttendanceLeavePayPolicy {
    private static final Set<String> PAID = Set.of(
            "ANNUAL", "SICK", "MARRIAGE", "MATERNITY", "BEREAVEMENT", "COMP_TIME");
    private static final Set<String> UNPAID = Set.of("PERSONAL");

    public boolean isPaid(String leaveType) {
        if (PAID.contains(leaveType)) {
            return true;
        }
        if (UNPAID.contains(leaveType)) {
            return false;
        }
        throw new BusinessException(2_07_005, "请假类型不合法");
    }
}
