package com.flowora.hr.modules.attendance.controller;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.attendance.dto.AttendanceGroupCommand;
import com.flowora.hr.modules.attendance.dto.CheckinCommand;
import com.flowora.hr.modules.attendance.dto.EmployeeShiftCommand;
import com.flowora.hr.modules.attendance.dto.LeaveApplicationCommand;
import com.flowora.hr.modules.attendance.vo.MonthlySummaryView;
import com.flowora.hr.modules.attendance.dto.OvertimeApplicationCommand;
import com.flowora.hr.modules.attendance.dto.RepairApplicationCommand;
import com.flowora.hr.modules.attendance.dto.WorkCalendarCommand;
import com.flowora.hr.modules.attendance.vo.WorkCalendarView;
import com.flowora.hr.modules.attendance.vo.EmployeeShiftView;
import com.flowora.hr.modules.attendance.vo.DailySummaryView;
import com.flowora.hr.modules.attendance.vo.AttendanceApplicationView;
import com.flowora.hr.modules.attendance.entity.WorkCalendar;
import com.flowora.hr.modules.attendance.entity.EmployeeShiftCalendar;
import com.flowora.hr.modules.attendance.entity.DailySummary;
import com.flowora.hr.modules.attendance.entity.LeaveRequest;
import com.flowora.hr.modules.attendance.entity.OvertimeRequest;
import com.flowora.hr.modules.attendance.entity.RepairRequest;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.integration.AttendanceCurrentUserGateway;
import com.flowora.hr.modules.attendance.service.AttendanceApplicationService;
import com.flowora.hr.modules.attendance.service.AttendanceCheckinService;
import com.flowora.hr.modules.attendance.service.AttendanceDailySummaryService;
import com.flowora.hr.modules.attendance.service.AttendanceGroupService;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlyReviewService;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryService;
import com.flowora.hr.modules.attendance.service.AttendanceOverviewService;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.attendance.service.EmployeeShiftCalendarService;
import com.flowora.hr.modules.attendance.service.WorkCalendarService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {
    private final AttendanceGroupService groupService;
    private final WorkCalendarService calendarService;
    private final EmployeeShiftCalendarService shiftService;
    private final AttendanceCheckinService checkinService;
    private final AttendanceApplicationService applicationService;
    private final AttendanceQueryService queryService;
    private final AttendanceDailySummaryService dailySummaryService;
    private final AttendanceMonthlySummaryService monthlySummaryService;
    private final AttendanceMonthlyReviewService monthlyReviewService;
    @Autowired
    private AttendanceOverviewService overviewService;
    private final ObjectProvider<AttendanceCurrentUserGateway> currentUserProvider;

    public AttendanceController(AttendanceGroupService groupService, WorkCalendarService calendarService,
                                EmployeeShiftCalendarService shiftService, AttendanceCheckinService checkinService,
                                AttendanceApplicationService applicationService, AttendanceQueryService queryService,
                                AttendanceDailySummaryService dailySummaryService,
                                AttendanceMonthlySummaryService monthlySummaryService,
                                AttendanceMonthlyReviewService monthlyReviewService,
                                ObjectProvider<AttendanceCurrentUserGateway> currentUserProvider) {
        this.groupService = groupService;
        this.calendarService = calendarService;
        this.shiftService = shiftService;
        this.checkinService = checkinService;
        this.applicationService = applicationService;
        this.queryService = queryService;
        this.dailySummaryService = dailySummaryService;
        this.monthlySummaryService = monthlySummaryService;
        this.monthlyReviewService = monthlyReviewService;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping("/groups")
    @PreAuthorize("hasAuthority('att:group:manage')")
    public Result<?> createGroup(@Valid @RequestBody AttendanceGroupCommand command) {
        return Result.success(groupService.create(command, current().currentUserId()));
    }

    @PutMapping("/groups/{id}")
    @PreAuthorize("hasAuthority('att:group:manage')")
    public Result<?> updateGroup(@PathVariable Long id, @Valid @RequestBody AttendanceGroupCommand command) {
        return Result.success(groupService.update(id, command, current().currentUserId()));
    }

    @GetMapping("/groups")
    @PreAuthorize("hasAuthority('att:group:manage')")
    public Result<?> groups(@RequestParam(defaultValue = "1") long page,
                            @RequestParam(defaultValue = "20") long size,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) String keyword,
                            @RequestParam(defaultValue = "createTime") String sortBy,
                            @RequestParam(defaultValue = "false") boolean ascending) {
        return Result.success(groupService.page(page, size, status, keyword, sortBy, ascending));
    }

    @GetMapping("/work-calendar")
    @PreAuthorize("hasAuthority('att:group:manage')")
    public Result<?> calendar(@RequestParam String month) {
        return Result.success(calendarService.listMonth(month).stream().map(this::toView).toList());
    }

    @PostMapping("/work-calendar")
    @PreAuthorize("hasAuthority('att:group:manage')")
    public Result<?> saveCalendar(@Valid @RequestBody List<@Valid WorkCalendarCommand> commands) {
        return Result.success(calendarService.saveAll(commands, current().currentUserId()).stream()
                .map(this::toView).toList());
    }

    @PutMapping("/work-calendar/{id}")
    @PreAuthorize("hasAuthority('att:group:manage')")
    public Result<?> updateCalendar(@PathVariable Long id, @Valid @RequestBody WorkCalendarCommand command) {
        return Result.success(toView(calendarService.update(id, command, current().currentUserId())));
    }

    @PostMapping("/employee-shifts")
    @PreAuthorize("hasAuthority('att:group:manage')")
    public Result<?> saveShift(@Valid @RequestBody EmployeeShiftRequest command) {
        Long employeeId = allowedEmployee(command.employeeId(), "att:group:manage");
        EmployeeShiftCommand secured = new EmployeeShiftCommand(employeeId, command.shiftDate(),
                command.attendanceGroupId(), command.shiftType(), command.onDutyTime(), command.offDutyTime(),
                command.status(), command.remark(), current().currentUserId());
        return Result.success(toView(shiftService.save(secured)));
    }

    @PutMapping("/employee-shifts/{id}")
    @PreAuthorize("hasAuthority('att:group:manage')")
    public Result<?> updateShift(@PathVariable Long id, @Valid @RequestBody EmployeeShiftRequest command) {
        Long employeeId = allowedEmployee(command.employeeId(), "att:group:manage");
        EmployeeShiftCommand secured = new EmployeeShiftCommand(employeeId, command.shiftDate(),
                command.attendanceGroupId(), command.shiftType(), command.onDutyTime(), command.offDutyTime(),
                command.status(), command.remark(), current().currentUserId());
        return Result.success(toView(shiftService.update(id, secured)));
    }

    @GetMapping("/employee-shifts")
    @PreAuthorize("hasAuthority('att:group:manage')")
    public Result<?> shifts(@RequestParam String month,
                            @RequestParam(required = false) List<Long> employeeIds,
                            @RequestParam(defaultValue = "1") long page,
                            @RequestParam(defaultValue = "20") long size) {
        List<Long> scope = current().resolveEmployeeScope("att:group:manage",
                employeeIds == null ? List.of() : employeeIds);
        return Result.success(queryService.shifts(scope, month, page, size));
    }

    @PostMapping("/checkin")
    @PreAuthorize("hasAuthority('att:record:checkin')")
    public Result<?> checkin(@Valid @RequestBody CheckinCommand command) {
        return Result.success(checkinService.checkin(current().currentEmployeeId(), command));
    }

    @GetMapping("/checkin/today")
    @PreAuthorize("hasAuthority('att:record:checkin')")
    public Result<?> todayCheckinStatus() {
        return Result.success(checkinService.todayStatus(current().currentEmployeeId()));
    }

    @GetMapping("/records")
    @PreAuthorize("hasAuthority('att:record:view')")
    public Result<?> records(@RequestParam String month,
                             @RequestParam(required = false) List<Long> employeeIds,
                             @RequestParam(defaultValue = "1") long page,
                             @RequestParam(defaultValue = "20") long size) {
        List<Long> scope = current().resolveEmployeeScope("att:record:view",
                employeeIds == null ? List.of() : employeeIds);
        return Result.success(queryService.records(scope, month, page, size));
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyAuthority('att:group:manage','att:record:view','att:summary:review')")
    public Result<?> overview(@RequestParam String month) {
        String permission = grantedPermission("att:record:view", "att:summary:review", "att:group:manage");
        return Result.success(overviewService.overview(current().resolveEmployeeScope(permission, List.of()), month));
    }

    @PostMapping("/leaves")
    @PreAuthorize("hasAuthority('att:leave:apply')")
    public Result<?> leave(@Valid @RequestBody LeaveApplicationCommand command) {
        AttendanceCurrentUserGateway user = current();
        return Result.success(toView(applicationService.submitLeave(user.currentEmployeeId(), user.currentUserId(), command)));
    }

    @GetMapping("/leaves/me")
    @PreAuthorize("hasAuthority('att:leave:apply')")
    public Result<?> myLeaves(@RequestParam String month, @RequestParam(required = false) String status,
                              @RequestParam(defaultValue = "1") long page,
                              @RequestParam(defaultValue = "20") long size) {
        return Result.success(queryService.myLeaves(current().currentEmployeeId(), month, status, page, size));
    }

    @PostMapping("/overtimes")
    @PreAuthorize("hasAuthority('att:overtime:apply')")
    public Result<?> overtime(@Valid @RequestBody OvertimeApplicationCommand command) {
        AttendanceCurrentUserGateway user = current();
        return Result.success(toView(applicationService.submitOvertime(user.currentEmployeeId(), user.currentUserId(), command)));
    }

    @PostMapping("/repairs")
    @PreAuthorize("hasAuthority('att:repair:apply')")
    public Result<?> repair(@Valid @RequestBody RepairApplicationCommand command) {
        AttendanceCurrentUserGateway user = current();
        return Result.success(toView(applicationService.submitRepair(user.currentEmployeeId(), user.currentUserId(), command)));
    }

    @GetMapping("/balances/me")
    @PreAuthorize("hasAnyAuthority('att:leave:apply','report:personal:view')")
    public Result<?> balances(@RequestParam(required = false) Integer year) {
        return Result.success(queryService.myBalances(current().currentEmployeeId(), year));
    }

    @PostMapping("/summaries/daily/recalculate")
    @PreAuthorize("hasAuthority('att:summary:review')")
    public Result<?> recalculateDaily(@Valid @RequestBody DailySummaryCommand command) {
        Long employeeId = allowedEmployee(command.employeeId(), "att:summary:review");
        return Result.success(toView(dailySummaryService.recalculate(employeeId, command.workDate())));
    }

    @PostMapping("/summaries/monthly/generate")
    @PreAuthorize("hasAuthority('att:summary:review')")
    public Result<?> generateMonthly(@Valid @RequestBody MonthlySummaryCommand command) {
        Long employeeId = allowedEmployee(command.employeeId(), "att:summary:review");
        return Result.success(toView(monthlySummaryService.generate(employeeId, command.summaryMonth())));
    }

    @PostMapping("/summaries/monthly/{id}/review")
    @PreAuthorize("hasAuthority('att:summary:review')")
    public Result<?> reviewMonthly(@PathVariable Long id, @Valid @RequestBody MonthlyReviewCommand command) {
        return Result.success(toView(monthlyReviewService.review(id, command.action(), current().currentUserId())));
    }

    @GetMapping("/summaries/monthly")
    @PreAuthorize("hasAuthority('att:summary:review') or hasAuthority('att:record:view')")
    public Result<?> monthly(@RequestParam String month, @RequestParam(required = false) String status,
                             @RequestParam(required = false) List<Long> employeeIds,
                             @RequestParam(defaultValue = "1") long page,
                             @RequestParam(defaultValue = "20") long size) {
        String permission = grantedPermission("att:record:view", "att:summary:review");
        List<Long> scope = current().resolveEmployeeScope(permission,
                employeeIds == null ? List.of() : employeeIds);
        return Result.success(queryService.monthly(scope, month, status, page, size));
    }

    @GetMapping("/summaries/monthly/me")
    @PreAuthorize("hasAnyAuthority('att:record:view','report:personal:view')")
    public Result<?> myMonthlySummary(@RequestParam String month) {
        return Result.success(queryService.myMonthlySummary(current().currentEmployeeId(), month));
    }

    private AttendanceCurrentUserGateway current() {
        AttendanceCurrentUserGateway gateway = currentUserProvider.getIfAvailable();
        if (gateway == null) throw new BusinessException(2_01_001, "当前用户上下文尚未装配");
        return gateway;
    }

    private Long allowedEmployee(Long employeeId, String permission) {
        List<Long> allowed = current().resolveEmployeeScope(permission, List.of(employeeId));
        if (!allowed.contains(employeeId)) throw new BusinessException(2_07_001, "无权操作该员工考勤数据");
        return employeeId;
    }

    private String grantedPermission(String... candidates) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            for (String candidate : candidates) {
                boolean granted = authentication.getAuthorities().stream()
                        .anyMatch(authority -> candidate.equals(authority.getAuthority()));
                if (granted) return candidate;
            }
        }
        throw new BusinessException(2_07_001, "无权访问考勤数据");
    }

    private MonthlySummaryView toView(MonthlySummary item) {
        return new MonthlySummaryView(item.getId(), item.getEmployeeId(), item.getSummaryMonth(), item.getWorkDays(),
                item.getActualWorkDays(), item.getLateCount(), item.getLateMinutes(), item.getEarlyLeaveCount(),
                item.getEarlyLeaveMinutes(), item.getAbsenceDays(), item.getLeaveDays(), item.getPaidLeaveDays(),
                item.getUnpaidLeaveDays(), item.getOvertimeHours(), item.getCompTimeHours(),
                item.getPayableOvertimeHours(), item.getStatus(), item.getReviewerId(), item.getReviewTime());
    }

    private WorkCalendarView toView(WorkCalendar item) {
        return new WorkCalendarView(item.getId(), item.getCalendarDate(), item.getDayType(),
                item.getHolidayName(), item.getRemark());
    }

    private EmployeeShiftView toView(EmployeeShiftCalendar item) {
        return new EmployeeShiftView(item.getId(), item.getEmployeeId(), item.getShiftDate(),
                item.getAttendanceGroupId(), item.getShiftType(), item.getOnDutyTime(), item.getOffDutyTime(),
                item.getStatus(), item.getRemark());
    }

    private DailySummaryView toView(DailySummary item) {
        return new DailySummaryView(item.getId(), item.getEmployeeId(), item.getWorkDate(), item.getOnDutyTime(),
                item.getOffDutyTime(), item.getLateMinutes(), item.getEarlyLeaveMinutes(), item.getAbsenceHours(),
                item.getLeaveHours(), item.getOvertimeHours(), item.getAttendanceResult(), item.getCalcTime());
    }

    private AttendanceApplicationView toView(LeaveRequest item) {
        return new AttendanceApplicationView(item.getId(), "LEAVE", item.getBusinessCode(), item.getEmployeeId(),
                item.getLeaveType(), null, item.getStartTime(), item.getEndTime(), item.getDurationHours(),
                item.getReason(), item.getApprovalStatus(), item.getProcessInstanceId(), item.getSubmitTime());
    }

    private AttendanceApplicationView toView(OvertimeRequest item) {
        return new AttendanceApplicationView(item.getId(), "OVERTIME", item.getBusinessCode(), item.getEmployeeId(),
                item.getConvertType(), null, item.getStartTime(), item.getEndTime(), item.getDurationHours(),
                item.getReason(), item.getApprovalStatus(), item.getProcessInstanceId(), item.getSubmitTime());
    }

    private AttendanceApplicationView toView(RepairRequest item) {
        return new AttendanceApplicationView(item.getId(), "REPAIR", item.getBusinessCode(), item.getEmployeeId(),
                item.getCheckType(), item.getWorkDate(), item.getRepairTime(), item.getRepairTime(), null,
                item.getReason(), item.getApprovalStatus(), item.getProcessInstanceId(), item.getSubmitTime());
    }

    public record DailySummaryCommand(@NotNull @Positive Long employeeId, @NotNull LocalDate workDate) { }
    public record MonthlySummaryCommand(@NotNull @Positive Long employeeId,
                                        @NotBlank @Size(max = 7) String summaryMonth) { }
    public record MonthlyReviewCommand(@NotBlank String action) { }
    public record EmployeeShiftRequest(@NotNull @Positive Long employeeId,
                                       @NotNull LocalDate shiftDate,
                                       @NotNull @Positive Long attendanceGroupId,
                                       @NotBlank String shiftType,
                                       java.time.LocalTime onDutyTime,
                                       java.time.LocalTime offDutyTime,
                                       @NotBlank String status,
                                       @Size(max = 500) String remark) { }
}
