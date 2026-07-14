package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.attendance.dto.AttendanceRecordView;
import com.flowora.hr.modules.attendance.dto.LeaveBalanceView;
import com.flowora.hr.modules.attendance.dto.LeaveRequestView;
import com.flowora.hr.modules.attendance.dto.MonthlySummaryView;
import com.flowora.hr.modules.attendance.dto.EmployeeShiftView;

import java.util.List;

public interface AttendanceQueryService {
    PageResult<AttendanceRecordView> records(List<Long> employeeIds, String month, long page, long size);

    PageResult<LeaveRequestView> myLeaves(Long employeeId, String month, String status, long page, long size);

    List<LeaveBalanceView> myBalances(Long employeeId, Integer year);

    PageResult<MonthlySummaryView> monthly(List<Long> employeeIds, String month, String status, long page, long size);

    PageResult<EmployeeShiftView> shifts(List<Long> employeeIds, String month, long page, long size);
}
