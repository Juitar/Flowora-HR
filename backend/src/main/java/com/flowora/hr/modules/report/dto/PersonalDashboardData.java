package com.flowora.hr.modules.report.dto;

import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.attendance.dto.LeaveBalanceView;
import com.flowora.hr.modules.salary.dto.PayslipListView;

import java.util.List;

public record PersonalDashboardData(ConfirmedMonthlySummary attendance,
                                    List<LeaveBalanceView> leaveBalances,
                                    PayslipListView payslip) {
}
