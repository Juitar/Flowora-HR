package com.flowora.hr.modules.attendance.facade;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.YearMonth;

@Service
@RequiredArgsConstructor
public class MyMonthlyAttendanceSummaryFacadeImpl implements MyMonthlyAttendanceSummaryFacade {
    private final CurrentUserProvider users;
    private final MonthlySummaryMapper summaries;

    @Override
    public MyMonthlyAttendanceSummary queryMyMonthlySummary(YearMonth month) {
        if (month == null || users.currentUser().employeeId() == null) return null;

        MonthlySummary summary = summaries.selectOne(new LambdaQueryWrapper<MonthlySummary>()
                .eq(MonthlySummary::getEmployeeId, users.currentUser().employeeId())
                .eq(MonthlySummary::getSummaryMonth, month.toString()));
        if (summary == null) return null;

        return new MyMonthlyAttendanceSummary(summary.getWorkDays(), summary.getActualWorkDays(),
                summary.getLateCount(), summary.getLateMinutes(), summary.getEarlyLeaveCount(),
                summary.getEarlyLeaveMinutes(), summary.getLeaveDays(), summary.getOvertimeHours(),
                summary.getAbsenceDays(), summary.getCompTimeHours(), summary.getStatus());
    }
}
