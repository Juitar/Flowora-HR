package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlyLockService;
import com.flowora.hr.modules.salary.dto.CancelSalaryBatchCommand;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryBatchCancelOperation;
import com.flowora.hr.modules.salary.entity.SalaryBatchMember;
import com.flowora.hr.modules.salary.entity.SalaryTaxAccumulationContribution;
import com.flowora.hr.modules.salary.entity.TaxAccumulation;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchCancelOperationMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.mapper.SalaryTaxAccumulationContributionMapper;
import com.flowora.hr.modules.salary.mapper.TaxAccumulationMapper;
import com.flowora.hr.modules.salary.service.SalaryBatchCancellationService;
import com.flowora.hr.modules.salary.service.SalaryBatchStateMachine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class SalaryBatchCancellationServiceImpl implements SalaryBatchCancellationService {
    private final SalaryBatchMapper batchMapper;
    private final SalaryBatchMemberMapper memberMapper;
    private final PayslipMapper payslipMapper;
    private final TaxAccumulationMapper taxMapper;
    private final SalaryTaxAccumulationContributionMapper contributionMapper;
    private final SalaryBatchCancelOperationMapper operationMapper;
    private final AttendanceMonthlyLockService attendanceLockService;
    private final SalaryBatchStateMachine stateMachine;

    public SalaryBatchCancellationServiceImpl(SalaryBatchMapper batchMapper,
                                              SalaryBatchMemberMapper memberMapper,
                                              PayslipMapper payslipMapper,
                                              TaxAccumulationMapper taxMapper,
                                              SalaryTaxAccumulationContributionMapper contributionMapper,
                                              SalaryBatchCancelOperationMapper operationMapper,
                                              AttendanceMonthlyLockService attendanceLockService,
                                              SalaryBatchStateMachine stateMachine) {
        this.batchMapper = batchMapper;
        this.memberMapper = memberMapper;
        this.payslipMapper = payslipMapper;
        this.taxMapper = taxMapper;
        this.contributionMapper = contributionMapper;
        this.operationMapper = operationMapper;
        this.attendanceLockService = attendanceLockService;
        this.stateMachine = stateMachine;
    }

    @Override
    @Transactional
    public SalaryBatch cancel(CancelSalaryBatchCommand command) {
        CancelSalaryBatchCommand normalized = validate(command);
        SalaryBatchCancelOperation duplicate = findOperation(normalized.requestId());
        if (duplicate != null) {
            return duplicateResult(duplicate, normalized);
        }

        SalaryBatch batch = requiredBatch(normalized.batchId());
        if (!Objects.equals(batch.getVersion(), normalized.expectedVersion())) {
            throw new BusinessException(2_08_004, "薪资批次版本冲突");
        }
        String canceledStatus = stateMachine.transition(batch.getStatus(), "CANCEL");

        SalaryBatchCancelOperation operation = operation(normalized);
        if (operationMapper.insertIgnore(operation) != 1) {
            SalaryBatchCancelOperation concurrent = findOperation(normalized.requestId());
            if (concurrent != null) return duplicateResult(concurrent, normalized);
            throw business("薪资批次撤销操作记录失败");
        }

        rollbackTaxContribution(batch.getId());
        payslipMapper.delete(new LambdaQueryWrapper<Payslip>().eq(Payslip::getBatchId, batch.getId()));

        List<Long> employeeIds = memberMapper.selectList(new LambdaQueryWrapper<SalaryBatchMember>()
                        .eq(SalaryBatchMember::getBatchId, batch.getId())
                        .orderByAsc(SalaryBatchMember::getEmployeeId))
                .stream().map(SalaryBatchMember::getEmployeeId).toList();
        for (Long employeeId : employeeIds) {
            attendanceLockService.unlockIfOwned(employeeId, batch.getSalaryMonth(), batch.getId(),
                    attendanceUnlockRequestId(normalized.requestId(), employeeId));
        }

        batch.setStatus(canceledStatus);
        batch.setCanceledTime(operation.getProcessedTime());
        batch.setCancelOperatorId(normalized.operatorId());
        batch.setCancelReason(normalized.reason());
        if (batchMapper.updateById(batch) != 1) {
            throw new BusinessException(2_08_004, "薪资批次版本冲突");
        }
        return batch;
    }

    private void rollbackTaxContribution(Long batchId) {
        List<Payslip> payslips = payslipMapper.selectList(new LambdaQueryWrapper<Payslip>()
                .eq(Payslip::getBatchId, batchId));
        List<SalaryTaxAccumulationContribution> contributions = contributionMapper.selectList(
                new LambdaQueryWrapper<SalaryTaxAccumulationContribution>()
                        .eq(SalaryTaxAccumulationContribution::getBatchId, batchId)
                        .orderByAsc(SalaryTaxAccumulationContribution::getEmployeeId));
        Map<Long, SalaryTaxAccumulationContribution> byEmployee = new HashMap<>();
        for (SalaryTaxAccumulationContribution contribution : contributions) {
            if (contribution.getEmployeeId() == null
                    || byEmployee.putIfAbsent(contribution.getEmployeeId(), contribution) != null) {
                throw business("薪资批次个税贡献记录重复或不完整");
            }
        }
        if (payslips.size() != contributions.size()
                || payslips.stream().anyMatch(item -> !byEmployee.containsKey(item.getEmployeeId()))) {
            if (!payslips.isEmpty() || !contributions.isEmpty()) {
                throw business("薪资批次工资条与个税贡献记录不一致，不能撤销");
            }
            return;
        }
        for (SalaryTaxAccumulationContribution contribution : contributions) {
            TaxAccumulation current = taxMapper.selectOne(new LambdaQueryWrapper<TaxAccumulation>()
                    .eq(TaxAccumulation::getEmployeeId, contribution.getEmployeeId())
                    .eq(TaxAccumulation::getTaxYear, contribution.getTaxYear()));
            if (current == null || !matchesAfter(current, contribution)) {
                throw business("员工个税累计已被后续月份更新，不能撤销该薪资批次");
            }
            restoreBefore(current, contribution);
            if (taxMapper.updateById(current) != 1) {
                throw new BusinessException(2_08_004, "员工个税累计版本冲突");
            }
        }
    }

    private boolean matchesAfter(TaxAccumulation current, SalaryTaxAccumulationContribution value) {
        return same(current.getAccumulatedIncome(), value.getAfterAccumulatedIncome())
                && same(current.getAccumulatedDeduction(), value.getAfterAccumulatedDeduction())
                && same(current.getAccumulatedSpecialDeduction(), value.getAfterAccumulatedSpecialDeduction())
                && same(current.getAccumulatedTaxableIncome(), value.getAfterAccumulatedTaxableIncome())
                && same(current.getAccumulatedTax(), value.getAfterAccumulatedTax())
                && same(current.getAccumulatedPaidTax(), value.getAfterAccumulatedPaidTax());
    }

    private void restoreBefore(TaxAccumulation current, SalaryTaxAccumulationContribution value) {
        current.setAccumulatedIncome(value(value.getBeforeAccumulatedIncome()));
        current.setAccumulatedDeduction(value(value.getBeforeAccumulatedDeduction()));
        current.setAccumulatedSpecialDeduction(value(value.getBeforeAccumulatedSpecialDeduction()));
        current.setAccumulatedTaxableIncome(value(value.getBeforeAccumulatedTaxableIncome()));
        current.setAccumulatedTax(value(value.getBeforeAccumulatedTax()));
        current.setAccumulatedPaidTax(value(value.getBeforeAccumulatedPaidTax()));
    }

    private SalaryBatch duplicateResult(SalaryBatchCancelOperation existing, CancelSalaryBatchCommand command) {
        if (!Objects.equals(existing.getBatchId(), command.batchId())
                || !Objects.equals(existing.getExpectedVersion(), command.expectedVersion())
                || !Objects.equals(existing.getOperatorId(), command.operatorId())
                || !Objects.equals(existing.getReason(), command.reason())) {
            throw business("撤销请求幂等键已被其他操作使用");
        }
        SalaryBatch batch = requiredBatch(existing.getBatchId());
        if (!"CANCELED".equals(batch.getStatus())) {
            throw business("薪资批次撤销请求尚未完成，请稍后重试");
        }
        return batch;
    }

    private SalaryBatchCancelOperation findOperation(String requestId) {
        return operationMapper.selectOne(new LambdaQueryWrapper<SalaryBatchCancelOperation>()
                .eq(SalaryBatchCancelOperation::getRequestId, requestId));
    }

    private SalaryBatchCancelOperation operation(CancelSalaryBatchCommand command) {
        SalaryBatchCancelOperation operation = new SalaryBatchCancelOperation();
        operation.setId(IdWorker.getId());
        operation.setRequestId(command.requestId());
        operation.setBatchId(command.batchId());
        operation.setExpectedVersion(command.expectedVersion());
        operation.setOperatorId(command.operatorId());
        operation.setReason(command.reason());
        operation.setProcessedTime(LocalDateTime.now());
        return operation;
    }

    private CancelSalaryBatchCommand validate(CancelSalaryBatchCommand command) {
        if (command == null || command.batchId() == null || command.batchId() <= 0
                || command.expectedVersion() == null || command.expectedVersion() < 0
                || command.operatorId() == null || command.operatorId() <= 0
                || command.requestId() == null || command.requestId().isBlank()
                || command.requestId().length() > 64 || command.reason() == null
                || command.reason().isBlank() || command.reason().trim().length() > 500) {
            throw business("薪资批次撤销参数不完整或不合法");
        }
        return new CancelSalaryBatchCommand(command.batchId(), command.expectedVersion(), command.reason().trim(),
                command.requestId().trim(), command.operatorId());
    }

    private SalaryBatch requiredBatch(Long batchId) {
        SalaryBatch batch = batchMapper.selectById(batchId);
        if (batch == null) throw business("薪资批次不存在");
        return batch;
    }

    private String attendanceUnlockRequestId(String requestId, Long employeeId) {
        return UUID.nameUUIDFromBytes((requestId + ":CANCEL_UNLOCK:" + employeeId)
                .getBytes(StandardCharsets.UTF_8)).toString();
    }

    private boolean same(BigDecimal left, BigDecimal right) {
        return value(left).compareTo(value(right)) == 0;
    }

    private BigDecimal value(BigDecimal input) {
        return input == null ? BigDecimal.ZERO.setScale(2) : input;
    }

    private BusinessException business(String message) {
        return new BusinessException(2_08_001, message);
    }
}
