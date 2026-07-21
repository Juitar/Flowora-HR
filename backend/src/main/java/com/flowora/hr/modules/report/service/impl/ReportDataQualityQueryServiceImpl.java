package com.flowora.hr.modules.report.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.report.dto.ReportDataQualityScope;
import com.flowora.hr.modules.report.vo.ReportDataQualityIssueView;
import com.flowora.hr.modules.report.entity.ReportDataQualityIssue;
import com.flowora.hr.modules.report.mapper.ReportDataQualityIssueMapper;
import com.flowora.hr.modules.report.service.ReportDataQualityQueryService;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class ReportDataQualityQueryServiceImpl implements ReportDataQualityQueryService {
    private static final Set<String> DOMAINS = Set.of("EMPLOYEE", "ATTENDANCE", "SALARY", "REPORT");
    private static final Set<String> STATUSES = Set.of("OPEN", "RESOLVED", "IGNORED");
    private static final Set<String> EMPLOYEE_SCOPED_SOURCES = Set.of(
            "EMPLOYEE_SUMMARY", "BANK_PAYMENT_PROFILE", "ATT_MONTHLY_SUMMARY_MISSING");
    private final ReportDataQualityIssueMapper mapper;

    public ReportDataQualityQueryServiceImpl(ReportDataQualityIssueMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageResult<ReportDataQualityIssueView> page(String month, List<String> domains, String status,
                                                       List<Long> employeeIds, List<Long> departmentIds,
                                                       long page, long size) {
        try { YearMonth.parse(month); } catch (RuntimeException exception) {
            throw new BusinessException(2_12_003, "数据质量问题月份不合法");
        }
        if (page < 1 || size < 1 || size > 200) throw new BusinessException(2_12_003, "分页参数不合法");
        if (domains == null || domains.isEmpty() || !DOMAINS.containsAll(domains)
                || status != null && !status.isBlank() && !STATUSES.contains(status)
                || employeeIds == null || departmentIds == null) {
            throw new BusinessException(2_12_003, "数据质量问题筛选条件不合法");
        }
        boolean reportGlobal = domains.contains("REPORT");
        if (employeeIds.isEmpty() && departmentIds.isEmpty() && !reportGlobal) {
            return new PageResult<>(0, page, size, List.of());
        }
        LambdaQueryWrapper<ReportDataQualityIssue> query = new LambdaQueryWrapper<ReportDataQualityIssue>()
                .eq(ReportDataQualityIssue::getSummaryMonth, month)
                .in(ReportDataQualityIssue::getDataDomain, domains)
                .and(scope -> scope
                        .in(!departmentIds.isEmpty(), ReportDataQualityIssue::getDepartmentId, departmentIds)
                        .or(!employeeIds.isEmpty())
                        .and(!employeeIds.isEmpty(), employee -> employee
                                .in(ReportDataQualityIssue::getSourceType, EMPLOYEE_SCOPED_SOURCES)
                                .in(ReportDataQualityIssue::getSourceId, employeeIds))
                        .or(reportGlobal)
                        .and(reportGlobal, global -> global
                                .eq(ReportDataQualityIssue::getDataDomain, "REPORT")
                                .isNull(ReportDataQualityIssue::getDepartmentId)));
        if (status != null && !status.isBlank()) query.eq(ReportDataQualityIssue::getStatus, status);
        query.orderByDesc(ReportDataQualityIssue::getDetectedTime, ReportDataQualityIssue::getId);
        Page<ReportDataQualityIssue> result = mapper.selectPage(Page.of(page, size), query);
        return new PageResult<>(result.getTotal(), page, size, result.getRecords().stream().map(item ->
                new ReportDataQualityIssueView(item.getId(), item.getSummaryMonth(), item.getDataDomain(),
                        item.getSourceType(), item.getSourceId(), item.getDepartmentId(), item.getRuleCode(),
                        item.getSeverity(), item.getMessage(), item.getStatus(), item.getIgnoreReason(),
                        item.getDetectedTime(), item.getResolvedTime())).toList());
    }

    @Override
    public Optional<ReportDataQualityScope> scope(Long issueId) {
        if (issueId == null || issueId <= 0) return Optional.empty();
        ReportDataQualityIssue issue = mapper.selectById(issueId);
        if (issue == null) return Optional.empty();
        Long employeeId = EMPLOYEE_SCOPED_SOURCES.contains(issue.getSourceType())
                ? issue.getSourceId() : null;
        return Optional.of(new ReportDataQualityScope(
                issue.getDataDomain(), employeeId, issue.getDepartmentId()));
    }
}
