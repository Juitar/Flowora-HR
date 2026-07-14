package com.flowora.hr.modules.report.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.report.dto.ReportDataQualityIssueView;
import com.flowora.hr.modules.report.entity.ReportDataQualityIssue;
import com.flowora.hr.modules.report.mapper.ReportDataQualityIssueMapper;
import com.flowora.hr.modules.report.service.ReportDataQualityQueryService;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.List;

@Service
public class ReportDataQualityQueryServiceImpl implements ReportDataQualityQueryService {
    private final ReportDataQualityIssueMapper mapper;

    public ReportDataQualityQueryServiceImpl(ReportDataQualityIssueMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageResult<ReportDataQualityIssueView> page(String month, String domain, String status,
                                                       List<Long> departmentIds, long page, long size) {
        try { YearMonth.parse(month); } catch (RuntimeException exception) {
            throw new BusinessException(2_12_003, "数据质量问题月份不合法");
        }
        if (page < 1 || size < 1 || size > 200) throw new BusinessException(2_12_003, "分页参数不合法");
        if (departmentIds == null || departmentIds.isEmpty()) return new PageResult<>(0, page, size, List.of());
        LambdaQueryWrapper<ReportDataQualityIssue> query = new LambdaQueryWrapper<ReportDataQualityIssue>()
                .eq(ReportDataQualityIssue::getSummaryMonth, month)
                .in(ReportDataQualityIssue::getDepartmentId, departmentIds);
        if (domain != null && !domain.isBlank()) query.eq(ReportDataQualityIssue::getDataDomain, domain);
        if (status != null && !status.isBlank()) query.eq(ReportDataQualityIssue::getStatus, status);
        query.orderByDesc(ReportDataQualityIssue::getDetectedTime, ReportDataQualityIssue::getId);
        Page<ReportDataQualityIssue> result = mapper.selectPage(Page.of(page, size), query);
        return new PageResult<>(result.getTotal(), page, size, result.getRecords().stream().map(item ->
                new ReportDataQualityIssueView(item.getId(), item.getSummaryMonth(), item.getDataDomain(),
                        item.getSourceType(), item.getSourceId(), item.getDepartmentId(), item.getRuleCode(),
                        item.getSeverity(), item.getMessage(), item.getStatus(), item.getIgnoreReason(),
                        item.getDetectedTime(), item.getResolvedTime())).toList());
    }
}
