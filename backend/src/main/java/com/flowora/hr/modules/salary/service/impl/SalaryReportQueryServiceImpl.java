package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.dto.SalaryCostSource;
import com.flowora.hr.modules.salary.dto.SalaryDetailSource;
import com.flowora.hr.modules.salary.dto.SalaryReportQuery;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryBatchMember;
import com.flowora.hr.modules.salary.entity.SalaryDetail;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.mapper.SalaryDetailMapper;
import com.flowora.hr.modules.salary.service.SalaryReportQueryService;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SalaryReportQueryServiceImpl implements SalaryReportQueryService {
    private final SalaryBatchMapper batchMapper;
    private final SalaryBatchMemberMapper memberMapper;
    private final PayslipMapper payslipMapper;
    private final SalaryDetailMapper detailMapper;

    public SalaryReportQueryServiceImpl(SalaryBatchMapper batchMapper,
                                        SalaryBatchMemberMapper memberMapper,
                                        PayslipMapper payslipMapper,
                                        SalaryDetailMapper detailMapper) {
        this.batchMapper = batchMapper;
        this.memberMapper = memberMapper;
        this.payslipMapper = payslipMapper;
        this.detailMapper = detailMapper;
    }

    @Override
    public List<SalaryCostSource> queryCostSources(SalaryReportQuery query) {
        QueryContext context = loadContext(query);
        if (context.batchById().isEmpty()) {
            return List.of();
        }
        return payslipMapper.selectList(new LambdaQueryWrapper<Payslip>()
                        .in(Payslip::getBatchId, context.batchById().keySet())
                        .in(Payslip::getEmployeeId, query.getEmployeeIds()))
                .stream()
                .map(payslip -> {
                    SalaryBatch batch = context.batchById().get(payslip.getBatchId());
                    return SalaryCostSource.builder()
                            .batchId(batch.getId())
                            .employeeId(payslip.getEmployeeId())
                            .salaryMonth(batch.getSalaryMonth())
                            .batchStatus(batch.getStatus())
                            .grossSalary(payslip.getGrossSalary())
                            .deductionAmount(payslip.getDeductionAmount())
                            .taxAmount(payslip.getTaxAmount())
                            .netSalary(payslip.getNetSalary())
                            .build();
                })
                .toList();
    }

    @Override
    public List<SalaryDetailSource> queryDetailSources(SalaryReportQuery query) {
        QueryContext context = loadContext(query);
        if (context.batchById().isEmpty()) {
            return List.of();
        }
        return detailMapper.selectList(new LambdaQueryWrapper<SalaryDetail>()
                        .in(SalaryDetail::getBatchId, context.batchById().keySet())
                        .in(SalaryDetail::getEmployeeId, query.getEmployeeIds()))
                .stream()
                .map(detail -> {
                    SalaryBatch batch = context.batchById().get(detail.getBatchId());
                    return SalaryDetailSource.builder()
                            .batchId(batch.getId())
                            .employeeId(detail.getEmployeeId())
                            .salaryMonth(batch.getSalaryMonth())
                            .batchStatus(batch.getStatus())
                            .itemCode(detail.getItemCode())
                            .itemName(detail.getItemName())
                            .amount(detail.getAmount())
                            .sourceType(detail.getSourceType())
                            .build();
                })
                .toList();
    }

    @Override
    public long countAbnormalBatches(SalaryReportQuery query) {
        validateBaseQuery(query);
        if (query.getEmployeeIds().isEmpty()) return 0;
        Set<Long> batchIds = memberMapper.selectList(new LambdaQueryWrapper<SalaryBatchMember>()
                        .in(SalaryBatchMember::getEmployeeId, query.getEmployeeIds()))
                .stream().map(SalaryBatchMember::getBatchId).collect(Collectors.toSet());
        if (batchIds.isEmpty()) return 0;
        List<SalaryBatch> batches = batchMapper.selectList(new LambdaQueryWrapper<SalaryBatch>()
                .in(SalaryBatch::getId, batchIds)
                .eq(SalaryBatch::getSalaryMonth, query.getSalaryMonth()));
        Set<Long> monthBatchIds = batches.stream().map(SalaryBatch::getId).collect(Collectors.toSet());
        if (monthBatchIds.isEmpty()) return 0;
        Set<Long> abnormal = new HashSet<>();
        batches.stream().filter(batch -> Set.of("FAILED", "BLOCKED").contains(batch.getStatus()))
                .map(SalaryBatch::getId).forEach(abnormal::add);
        payslipMapper.selectList(new LambdaQueryWrapper<Payslip>()
                        .in(Payslip::getBatchId, monthBatchIds)
                        .in(Payslip::getEmployeeId, query.getEmployeeIds())
                        .in(Payslip::getCalculationStatus, "WARN", "ANOMALY"))
                .stream().map(Payslip::getBatchId).forEach(abnormal::add);
        return abnormal.size();
    }

    private QueryContext loadContext(SalaryReportQuery query) {
        validateBaseQuery(query);
        if (query.getEmployeeIds().isEmpty()) {
            return new QueryContext(Map.of());
        }
        Set<String> statuses = switch (query.getCaliber()) {
            case "ESTIMATED" -> Set.of("APPROVED", "PUBLISHED");
            case "ACTUAL" -> Set.of("PAID", "LOCKED");
            default -> throw new BusinessException(2_08_001, "薪资报表口径不合法");
        };
        Map<Long, SalaryBatch> batches = batchMapper.selectList(new LambdaQueryWrapper<SalaryBatch>()
                        .eq(SalaryBatch::getSalaryMonth, query.getSalaryMonth())
                        .in(SalaryBatch::getStatus, statuses))
                .stream()
                .collect(Collectors.toMap(SalaryBatch::getId, Function.identity()));
        return new QueryContext(batches);
    }

    private void validateBaseQuery(SalaryReportQuery query) {
        if (query == null || query.getSalaryMonth() == null || query.getSalaryMonth().isBlank()
                || query.getEmployeeIds() == null) {
            throw new BusinessException(2_08_001, "薪资报表查询条件不完整");
        }
        try {
            YearMonth.parse(query.getSalaryMonth());
        } catch (DateTimeParseException exception) {
            throw new BusinessException(2_08_001, "薪资月份格式不合法");
        }
        if (query.getEmployeeIds().stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(query.getEmployeeIds()).size() != query.getEmployeeIds().size()) {
            throw new BusinessException(2_08_001, "薪资报表员工范围不合法");
        }
    }

    private record QueryContext(Map<Long, SalaryBatch> batchById) {
    }
}
