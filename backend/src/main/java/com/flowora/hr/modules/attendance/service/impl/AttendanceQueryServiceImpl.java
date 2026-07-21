package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.attendance.vo.AttendanceRecordView;
import com.flowora.hr.modules.attendance.vo.LeaveBalanceView;
import com.flowora.hr.modules.attendance.vo.LeaveRequestView;
import com.flowora.hr.modules.attendance.vo.MonthlySummaryView;
import com.flowora.hr.modules.attendance.vo.EmployeeShiftView;
import com.flowora.hr.modules.attendance.entity.AttendanceRecord;
import com.flowora.hr.modules.attendance.entity.LeaveBalance;
import com.flowora.hr.modules.attendance.entity.LeaveRequest;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.entity.EmployeeShiftCalendar;
import com.flowora.hr.modules.attendance.mapper.AttendanceRecordMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveBalanceMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveRequestMapper;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.mapper.EmployeeShiftCalendarMapper;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.List;

@Service
public class AttendanceQueryServiceImpl implements AttendanceQueryService {
    private final AttendanceRecordMapper recordMapper;
    private final LeaveRequestMapper leaveMapper;
    private final LeaveBalanceMapper balanceMapper;
    private final MonthlySummaryMapper monthlyMapper;
    private final EmployeeShiftCalendarMapper shiftMapper;

    public AttendanceQueryServiceImpl(AttendanceRecordMapper recordMapper, LeaveRequestMapper leaveMapper,
                                      LeaveBalanceMapper balanceMapper, MonthlySummaryMapper monthlyMapper,
                                      EmployeeShiftCalendarMapper shiftMapper) {
        this.recordMapper = recordMapper;
        this.leaveMapper = leaveMapper;
        this.balanceMapper = balanceMapper;
        this.monthlyMapper = monthlyMapper;
        this.shiftMapper = shiftMapper;
    }

    @Override
    public PageResult<AttendanceRecordView> records(List<Long> employeeIds, String month, long page, long size) {
        YearMonth value = month(month);
        page(page, size);
        if (employeeIds == null || employeeIds.isEmpty()) return new PageResult<>(0, page, size, List.of());
        java.time.LocalDate today = java.time.LocalDate.now();
        if (value.atDay(1).isAfter(today)) return new PageResult<>(0, page, size, List.of());
        Page<AttendanceRecord> result = recordMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<AttendanceRecord>().in(AttendanceRecord::getEmployeeId, employeeIds)
                        .ge(AttendanceRecord::getWorkDate, value.atDay(1))
                        .lt(AttendanceRecord::getWorkDate, value.plusMonths(1).atDay(1))
                        .le(AttendanceRecord::getWorkDate, today)
                        .orderByDesc(AttendanceRecord::getWorkDate, AttendanceRecord::getCheckTime));
        return new PageResult<>(result.getTotal(), page, size, result.getRecords().stream()
                .map(item -> new AttendanceRecordView(item.getId(), item.getEmployeeId(), item.getWorkDate(),
                        item.getCheckType(), item.getCheckTime(), item.getStatus(), item.getAbnormalReason())).toList());
    }

    @Override
    public PageResult<LeaveRequestView> myLeaves(Long employeeId, String month, String status, long page, long size) {
        employee(employeeId);
        YearMonth value = month(month);
        page(page, size);
        LambdaQueryWrapper<LeaveRequest> query = new LambdaQueryWrapper<LeaveRequest>()
                .eq(LeaveRequest::getEmployeeId, employeeId)
                .lt(LeaveRequest::getStartTime, value.plusMonths(1).atDay(1).atStartOfDay())
                .gt(LeaveRequest::getEndTime, value.atDay(1).atStartOfDay());
        if (status != null && !status.isBlank()) query.eq(LeaveRequest::getApprovalStatus, status);
        query.orderByDesc(LeaveRequest::getSubmitTime, LeaveRequest::getId);
        Page<LeaveRequest> result = leaveMapper.selectPage(Page.of(page, size), query);
        return new PageResult<>(result.getTotal(), page, size, result.getRecords().stream().map(item ->
                new LeaveRequestView(item.getId(), item.getBusinessCode(), item.getLeaveType(), item.getStartTime(),
                        item.getEndTime(), item.getDurationHours(), item.getReason(), item.getApprovalStatus(),
                        item.getProcessInstanceId(), item.getSubmitTime())).toList());
    }

    @Override
    public List<LeaveBalanceView> myBalances(Long employeeId, Integer year) {
        employee(employeeId);
        int value = year == null ? java.time.Year.now().getValue() : year;
        return balanceMapper.selectList(new LambdaQueryWrapper<LeaveBalance>()
                        .eq(LeaveBalance::getEmployeeId, employeeId).eq(LeaveBalance::getYear, value)
                        .orderByAsc(LeaveBalance::getLeaveType))
                .stream().map(item -> new LeaveBalanceView(item.getLeaveType(), item.getYear(), item.getTotalHours(),
                        item.getUsedHours(), item.getFrozenHours(), item.getRemainingHours())).toList();
    }

    @Override
    public MonthlySummaryView myMonthlySummary(Long employeeId, String month) {
        employee(employeeId);
        month(month);
        MonthlySummary summary = monthlyMapper.selectOne(new LambdaQueryWrapper<MonthlySummary>()
                .eq(MonthlySummary::getEmployeeId, employeeId)
                .eq(MonthlySummary::getSummaryMonth, month));
        return summary == null ? null : monthlyView(summary);
    }

    @Override
    public PageResult<MonthlySummaryView> monthly(List<Long> employeeIds, String month, String status,
                                                  long page, long size) {
        month(month); page(page, size);
        if (employeeIds == null || employeeIds.isEmpty()) return new PageResult<>(0, page, size, List.of());
        LambdaQueryWrapper<MonthlySummary> query = new LambdaQueryWrapper<MonthlySummary>()
                .in(MonthlySummary::getEmployeeId, employeeIds).eq(MonthlySummary::getSummaryMonth, month);
        if (status != null && !status.isBlank()) query.eq(MonthlySummary::getStatus, status);
        query.orderByAsc(MonthlySummary::getEmployeeId);
        Page<MonthlySummary> result = monthlyMapper.selectPage(Page.of(page, size), query);
        return new PageResult<>(result.getTotal(), page, size,
                result.getRecords().stream().map(this::monthlyView).toList());
    }

    @Override
    public PageResult<EmployeeShiftView> shifts(List<Long> employeeIds, String month, long page, long size) {
        YearMonth value = month(month); page(page, size);
        if (employeeIds == null || employeeIds.isEmpty()) return new PageResult<>(0, page, size, List.of());
        Page<EmployeeShiftCalendar> result = shiftMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<EmployeeShiftCalendar>()
                        .in(EmployeeShiftCalendar::getEmployeeId, employeeIds)
                        .ge(EmployeeShiftCalendar::getShiftDate, value.atDay(1))
                        .lt(EmployeeShiftCalendar::getShiftDate, value.plusMonths(1).atDay(1))
                        .orderByAsc(EmployeeShiftCalendar::getShiftDate, EmployeeShiftCalendar::getEmployeeId));
        return new PageResult<>(result.getTotal(), page, size, result.getRecords().stream().map(item ->
                new EmployeeShiftView(item.getId(), item.getEmployeeId(), item.getShiftDate(),
                        item.getAttendanceGroupId(), item.getShiftType(), item.getOnDutyTime(), item.getOffDutyTime(),
                        item.getStatus(), item.getRemark())).toList());
    }

    private YearMonth month(String value) {
        try { return YearMonth.parse(value); }
        catch (RuntimeException exception) { throw new BusinessException(2_07_005, "月份格式不合法"); }
    }

    private void page(long page, long size) {
        if (page < 1 || size < 1 || size > 200) throw new BusinessException(2_07_005, "分页参数不合法");
    }

    private void employee(Long employeeId) {
        if (employeeId == null || employeeId <= 0) {
            throw new BusinessException(2_07_001, "缺少有效员工上下文");
        }
    }

    private MonthlySummaryView monthlyView(MonthlySummary item) {
        return new MonthlySummaryView(item.getId(), item.getEmployeeId(), item.getSummaryMonth(),
                item.getWorkDays(), item.getActualWorkDays(), item.getLateCount(), item.getLateMinutes(),
                item.getEarlyLeaveCount(), item.getEarlyLeaveMinutes(), item.getAbsenceDays(),
                item.getLeaveDays(), item.getPaidLeaveDays(), item.getUnpaidLeaveDays(),
                item.getOvertimeHours(), item.getCompTimeHours(), item.getPayableOvertimeHours(),
                item.getStatus(), item.getReviewerId(), item.getReviewTime());
    }
}
