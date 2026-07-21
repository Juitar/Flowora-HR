package com.flowora.hr.modules.report.vo;

import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.attendance.vo.LeaveBalanceView;
import com.flowora.hr.modules.salary.vo.PayslipListView;

import java.util.List;

public record PersonalDashboardData(ConfirmedMonthlySummary attendance,
                                    List<LeaveBalanceView> leaveBalances,
                                    PayslipListView payslip) {
}
