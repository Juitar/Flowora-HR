package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.attendance.vo.AttendanceRecordView;
import com.flowora.hr.modules.attendance.vo.LeaveBalanceView;
import com.flowora.hr.modules.attendance.vo.LeaveRequestView;
import com.flowora.hr.modules.attendance.vo.MonthlySummaryView;
import com.flowora.hr.modules.attendance.vo.EmployeeShiftView;

import java.util.List;

public interface AttendanceQueryService {
    PageResult<AttendanceRecordView> records(List<Long> employeeIds, String month, long page, long size);

    PageResult<LeaveRequestView> myLeaves(Long employeeId, String month, String status, long page, long size);

    List<LeaveBalanceView> myBalances(Long employeeId, Integer year);

    MonthlySummaryView myMonthlySummary(Long employeeId, String month);

    PageResult<MonthlySummaryView> monthly(List<Long> employeeIds, String month, String status, long page, long size);

    PageResult<EmployeeShiftView> shifts(List<Long> employeeIds, String month, long page, long size);
}
