package com.flowora.hr.modules.attendance.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.integration.AttendanceCurrentUserGateway;
import com.flowora.hr.modules.attendance.service.AiAttendanceReadFacade;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.attendance.vo.MonthlySummaryView;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AiAttendanceReadFacadeImpl implements AiAttendanceReadFacade {
    private final AttendanceQueryService queries;
    private final ObjectProvider<AttendanceCurrentUserGateway> currentUsers;

    @Override public MonthlySummaryView mySummary(String month) { return queries.myMonthlySummary(current().currentEmployeeId(), month(month)); }

    @Override public MonthlySummaryView employeeSummary(Long employeeId, String month) {
        Long allowed = allowed(employeeId, "att:summary:review");
        return queries.monthly(List.of(allowed), month(month), null, 1, 1).getRecords().stream().findFirst().orElse(null);
    }

    @Override public List<MonthlySummaryView> anomalies(String month, int size) {
        int limit = Math.max(1, Math.min(size, 20));
        List<Long> scope = current().resolveEmployeeScope("att:summary:review", List.of());
        return queries.monthly(scope, month(month), null, 1, limit).getRecords().stream()
                .filter(value -> value.lateCount() > 0 || value.earlyLeaveCount() > 0 || value.absenceDays().signum() > 0).toList();
    }

    @Override public List<?> leaveBalance(Integer year) { return queries.myBalances(current().currentEmployeeId(), year); }

    private Long allowed(Long employeeId, String permission) {
        if (employeeId == null || !current().resolveEmployeeScope(permission, List.of(employeeId)).contains(employeeId)) {
            throw new BusinessException(2_07_001, "无权访问该员工考勤数据");
        }
        return employeeId;
    }

    private AttendanceCurrentUserGateway current() {
        AttendanceCurrentUserGateway gateway = currentUsers.getIfAvailable();
        if (gateway == null) throw new BusinessException(2_01_001, "当前用户上下文尚未装配");
        return gateway;
    }

    private String month(String value) { return YearMonth.parse(value).toString(); }
}
