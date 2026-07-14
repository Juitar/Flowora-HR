package com.flowora.hr.modules.report.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.report.dto.DataQualityViolation;
import com.flowora.hr.modules.report.entity.ReportDataQualityIssue;
import com.flowora.hr.modules.report.mapper.ReportDataQualityIssueMapper;
import com.flowora.hr.modules.report.service.ReportDataQualityIssueService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class ReportDataQualityIssueServiceImpl implements ReportDataQualityIssueService {
    private final ReportDataQualityIssueMapper issueMapper;

    public ReportDataQualityIssueServiceImpl(ReportDataQualityIssueMapper issueMapper) {
        this.issueMapper = issueMapper;
    }

    @Override
    @Transactional
    public void synchronizeSource(String summaryMonth, String dataDomain, String sourceType,
                                  Long sourceId, List<DataQualityViolation> currentViolations,
                                  LocalDateTime detectedTime, Long operatorId) {
        if (summaryMonth == null || summaryMonth.isBlank() || dataDomain == null || dataDomain.isBlank()
                || sourceType == null || sourceType.isBlank() || detectedTime == null) {
            throw new BusinessException(2_12_003, "数据质量问题同步条件不完整");
        }
        List<DataQualityViolation> violations = currentViolations == null ? List.of() : currentViolations;
        Set<String> activeRules = new HashSet<>();
        for (DataQualityViolation violation : violations) {
            validateScope(dataDomain, sourceType, sourceId, violation);
            if (!activeRules.add(violation.ruleCode())) {
                continue;
            }
            ReportDataQualityIssue issue = new ReportDataQualityIssue();
            issue.setSummaryMonth(summaryMonth);
            issue.setDataDomain(dataDomain);
            issue.setSourceType(sourceType);
            issue.setSourceId(sourceId);
            issue.setDepartmentId(violation.departmentId());
            issue.setRuleCode(violation.ruleCode());
            issue.setSeverity(violation.severity());
            issue.setMessage(violation.message());
            issue.setDetectedTime(detectedTime);
            issue.setCreatorId(operatorId);
            issue.setUpdaterId(operatorId);
            issueMapper.upsertOpen(issue);
        }

        LambdaQueryWrapper<ReportDataQualityIssue> query = new LambdaQueryWrapper<ReportDataQualityIssue>()
                .eq(ReportDataQualityIssue::getSummaryMonth, summaryMonth)
                .eq(ReportDataQualityIssue::getDataDomain, dataDomain)
                .eq(ReportDataQualityIssue::getSourceType, sourceType)
                .eq(ReportDataQualityIssue::getStatus, "OPEN");
        if (sourceId == null) {
            query.isNull(ReportDataQualityIssue::getSourceId);
        } else {
            query.eq(ReportDataQualityIssue::getSourceId, sourceId);
        }
        for (ReportDataQualityIssue existing : issueMapper.selectList(query)) {
            if (!activeRules.contains(existing.getRuleCode())) {
                existing.setStatus("RESOLVED");
                existing.setResolvedTime(detectedTime);
                existing.setResolverId(operatorId);
                existing.setUpdaterId(operatorId);
                issueMapper.updateById(existing);
            }
        }
    }

    @Override
    @Transactional
    public void ignore(Long issueId, String reason, Long resolverId, LocalDateTime resolvedTime) {
        if (issueId == null || resolverId == null || resolvedTime == null
                || reason == null || reason.isBlank() || reason.length() > 500) {
            throw new BusinessException(2_12_003, "忽略数据质量问题必须填写有效原因");
        }
        ReportDataQualityIssue issue = issueMapper.selectById(issueId);
        if (issue == null || !"OPEN".equals(issue.getStatus())) {
            throw new BusinessException(2_12_003, "数据质量问题不存在或状态不允许忽略");
        }
        issue.setStatus("IGNORED");
        issue.setIgnoreReason(reason);
        issue.setResolvedTime(resolvedTime);
        issue.setResolverId(resolverId);
        issue.setUpdaterId(resolverId);
        if (issueMapper.updateById(issue) != 1) {
            throw new BusinessException(2_12_003, "数据质量问题状态更新失败");
        }
    }

    private void validateScope(String dataDomain, String sourceType, Long sourceId,
                               DataQualityViolation violation) {
        if (violation == null || !Objects.equals(dataDomain, violation.dataDomain())
                || !Objects.equals(sourceType, violation.sourceType())
                || !Objects.equals(sourceId, violation.sourceId())
                || violation.ruleCode() == null || violation.ruleCode().isBlank()
                || violation.severity() == null || violation.message() == null) {
            throw new BusinessException(2_12_003, "数据质量问题与同步范围不一致");
        }
    }
}
