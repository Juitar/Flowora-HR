package com.flowora.hr.modules.attendance.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.MyMonthlyAttendanceSummary;
import com.flowora.hr.modules.attendance.integration.AttendanceCurrentUserGateway;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.attendance.service.AttendanceSelfServiceFacade;
import com.flowora.hr.modules.attendance.vo.MonthlySummaryView;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.Optional;

@Service
public class AttendanceSelfServiceFacadeImpl implements AttendanceSelfServiceFacade {
    /** Stable business code for a signed-in account without an employee binding. */
    public static final int EMPLOYEE_NOT_BOUND = 2_07_006;

    private static final String EMPLOYEE_NOT_BOUND_MESSAGE = "当前账号未绑定员工档案";

    private final AttendanceQueryService queryService;
    private final ObjectProvider<AttendanceCurrentUserGateway> currentUserProvider;

    public AttendanceSelfServiceFacadeImpl(AttendanceQueryService queryService,
                                           ObjectProvider<AttendanceCurrentUserGateway> currentUserProvider) {
        this.queryService = queryService;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public Optional<MyMonthlyAttendanceSummary> queryMyMonthlySummary(YearMonth month) {
        if (month == null) throw new BusinessException(2_07_005, "月份不能为空");
        MonthlySummaryView summary = queryService.myMonthlySummary(currentEmployeeId(), month.toString());
        return Optional.ofNullable(summary).map(this::toSummary);
    }

    private Long currentEmployeeId() {
        AttendanceCurrentUserGateway currentUser = currentUserProvider.getIfAvailable();
        if (currentUser == null) throw new BusinessException(2_01_001, "当前用户上下文尚未装配");
        try {
            Long employeeId = currentUser.currentEmployeeId();
            if (employeeId == null || employeeId <= 0) throw employeeNotBound();
            return employeeId;
        } catch (BusinessException exception) {
            if (exception.getStatus() == HttpStatus.FORBIDDEN
                    && EMPLOYEE_NOT_BOUND_MESSAGE.equals(exception.getMessage())) {
                throw employeeNotBound();
            }
            throw exception;
        }
    }

    private BusinessException employeeNotBound() {
        return new BusinessException(EMPLOYEE_NOT_BOUND, EMPLOYEE_NOT_BOUND_MESSAGE);
    }

    private MyMonthlyAttendanceSummary toSummary(MonthlySummaryView source) {
        return new MyMonthlyAttendanceSummary(source.workDays(), source.actualWorkDays(),
                source.lateCount(), source.lateMinutes(), source.earlyLeaveCount(), source.earlyLeaveMinutes(),
                source.absenceDays(), source.leaveDays(), source.overtimeHours(), source.compTimeHours(),
                source.status());
    }
}
