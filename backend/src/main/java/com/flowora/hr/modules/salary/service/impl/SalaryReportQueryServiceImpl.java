package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.dto.SalaryCostSource;
import com.flowora.hr.modules.salary.dto.SalaryDetailSource;
import com.flowora.hr.modules.salary.dto.SalaryReportQuery;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryDetail;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryDetailMapper;
import com.flowora.hr.modules.salary.service.SalaryReportQueryService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SalaryReportQueryServiceImpl implements SalaryReportQueryService {
    private final SalaryBatchMapper batchMapper;
    private final PayslipMapper payslipMapper;
    private final SalaryDetailMapper detailMapper;

    public SalaryReportQueryServiceImpl(SalaryBatchMapper batchMapper, PayslipMapper payslipMapper,
                                        SalaryDetailMapper detailMapper) {
        this.batchMapper = batchMapper;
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

    private QueryContext loadContext(SalaryReportQuery query) {
        if (query == null || query.getSalaryMonth() == null || query.getSalaryMonth().isBlank()
                || query.getEmployeeIds() == null) {
            throw new BusinessException(2_08_001, "薪资报表查询条件不完整");
        }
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

    private record QueryContext(Map<Long, SalaryBatch> batchById) {
    }
}
