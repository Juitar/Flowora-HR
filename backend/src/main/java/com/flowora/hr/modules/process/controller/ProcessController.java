package com.flowora.hr.modules.process.controller;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.dto.CancelProcessRequest;
import com.flowora.hr.modules.process.dto.TaskActionRequest;
import com.flowora.hr.modules.process.dto.UrgeTaskRequest;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.service.ProcessDefinitionQueryService;
import com.flowora.hr.modules.process.service.ProcessStatisticsService;
import com.flowora.hr.modules.process.vo.PageVO;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import com.flowora.hr.modules.process.vo.ProcessInstanceVO;
import com.flowora.hr.modules.process.vo.ProcessTaskVO;
import com.flowora.hr.modules.process.vo.ProcessDefinitionVO;
import com.flowora.hr.modules.process.vo.ProcessStatisticsSummaryVO;
import com.flowora.hr.modules.process.vo.ProcessStatisticsTrendVO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
@RequestMapping("/api/process")
public class ProcessController {
    private final ProcessApplicationService processService;
    private final ProcessDefinitionQueryService definitionQueryService;
    private final ProcessStatisticsService statisticsService;

    public ProcessController(ProcessApplicationService processService,
                             ProcessDefinitionQueryService definitionQueryService,
                             ProcessStatisticsService statisticsService) {
        this.processService = processService;
        this.definitionQueryService = definitionQueryService;
        this.statisticsService = statisticsService;
    }

    @GetMapping("/definitions")
    @PreAuthorize("hasAuthority('process:task:list')")
    public Result<List<ProcessDefinitionVO>> definitions() {
        return Result.success(definitionQueryService.list());
    }

    @GetMapping("/statistics/summary")
    @PreAuthorize("hasAuthority('process:task:list')")
    public Result<ProcessStatisticsSummaryVO> statisticsSummary(
            @RequestParam(defaultValue = "30") String days,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(statisticsService.summary(statisticsDays(days), principal));
    }

    @GetMapping("/statistics/trend")
    @PreAuthorize("hasAuthority('process:task:list')")
    public Result<ProcessStatisticsTrendVO> statisticsTrend(
            @RequestParam(defaultValue = "30") String days,
            @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(statisticsService.trend(statisticsDays(days), principal));
    }

    @GetMapping("/tasks/my-pending")
    @PreAuthorize("hasAuthority('process:task:list')")
    public Result<PageVO<ProcessTaskVO>> pending(@RequestParam(defaultValue = "1") long page,
                                                 @RequestParam(defaultValue = "20") long pageSize,
                                                 @RequestParam(required = false) String processType,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) String dateFrom,
                                                 @RequestParam(required = false) String dateTo,
                                                 @AuthenticationPrincipal AuthPrincipal principal) {
        SubmittedWindow window = submittedWindow(dateFrom, dateTo);
        return Result.success(processService.myPending(page, pageSize, processType, keyword,
                window.from(), window.before(), principal));
    }

    @GetMapping("/tasks/my-completed")
    @PreAuthorize("hasAuthority('process:task:list')")
    public Result<PageVO<ProcessTaskVO>> completed(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "20") long pageSize,
                                                   @RequestParam(required = false) String processType,
                                                   @RequestParam(required = false) String status,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String dateFrom,
                                                   @RequestParam(required = false) String dateTo,
                                                   @AuthenticationPrincipal AuthPrincipal principal) {
        SubmittedWindow window = submittedWindow(dateFrom, dateTo);
        return Result.success(processService.myCompleted(page, pageSize, processType, status, keyword,
                window.from(), window.before(), principal));
    }

    @GetMapping("/instances/my")
    @PreAuthorize("hasAuthority('process:instance:view')")
    public Result<PageVO<ProcessInstanceVO>> myInstances(@RequestParam(defaultValue = "1") long page,
                                                         @RequestParam(defaultValue = "20") long pageSize,
                                                         @RequestParam(required = false) String processType,
                                                         @RequestParam(required = false) String status,
                                                         @RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) String dateFrom,
                                                         @RequestParam(required = false) String dateTo,
                                                         @AuthenticationPrincipal AuthPrincipal principal) {
        SubmittedWindow window = submittedWindow(dateFrom, dateTo);
        return Result.success(processService.myInstances(page, pageSize, processType, status, keyword,
                window.from(), window.before(), principal));
    }

    @GetMapping("/instances/{id}")
    @PreAuthorize("hasAuthority('process:instance:view')")
    public Result<ProcessDetailVO> detail(@PathVariable Long id,
                                          @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.detail(id, principal));
    }

    @PostMapping("/tasks/{id}/approve")
    @PreAuthorize("hasAuthority('process:task:approve')")
    public Result<ProcessDetailVO> approve(@PathVariable Long id,
                                           @Valid @RequestBody TaskActionRequest request,
                                           @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.approve(id, request, principal));
    }

    @PostMapping("/tasks/{id}/reject")
    @PreAuthorize("hasAuthority('process:task:reject')")
    public Result<ProcessDetailVO> reject(@PathVariable Long id,
                                          @Valid @RequestBody TaskActionRequest request,
                                          @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.reject(id, request, principal));
    }

    @PostMapping("/tasks/{id}/urge")
    @PreAuthorize("hasAuthority('process:task:urge')")
    public Result<ProcessDetailVO> urge(@PathVariable Long id,
                                        @Valid @RequestBody UrgeTaskRequest request,
                                        @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.urge(id, request, principal));
    }

    @PostMapping("/instances/{id}/cancel")
    @PreAuthorize("hasAuthority('process:instance:cancel')")
    public Result<ProcessDetailVO> cancel(@PathVariable Long id,
                                          @Valid @RequestBody CancelProcessRequest request,
                                          @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.cancel(id, request, principal));
    }

    private int statisticsDays(String days) {
        try {
            return Integer.parseInt(days.trim());
        } catch (RuntimeException exception) {
            throw new BusinessException(ProcessErrorCode.STATISTICS_RANGE_INVALID,
                    "统计周期必须是 1 到 366 之间的整数", HttpStatus.BAD_REQUEST);
        }
    }

    private SubmittedWindow submittedWindow(String dateFrom, String dateTo) {
        try {
            LocalDate from = parseDate(dateFrom);
            LocalDate to = parseDate(dateTo);
            if (from != null && to != null && from.isAfter(to)) throw invalidDateRange();
            return new SubmittedWindow(from == null ? null : from.atStartOfDay(),
                    to == null ? null : to.plusDays(1).atStartOfDay());
        } catch (DateTimeParseException | ArithmeticException exception) {
            throw invalidDateRange();
        }
    }

    private LocalDate parseDate(String value) {
        return value == null || value.isBlank() ? null : LocalDate.parse(value.trim());
    }

    private BusinessException invalidDateRange() {
        return new BusinessException(ProcessErrorCode.QUERY_DATE_RANGE_INVALID,
                "日期范围必须使用 YYYY-MM-DD，且开始日期不能晚于结束日期", HttpStatus.BAD_REQUEST);
    }

    private record SubmittedWindow(LocalDateTime from, LocalDateTime before) {
    }
}
