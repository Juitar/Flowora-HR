package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.MonthlyLockOperation;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.MonthlyLockOperationMapper;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlyLockService;
import com.flowora.hr.modules.attendance.service.AttendanceSummaryRecalculationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Objects;

@Service
public class AttendanceMonthlyLockServiceImpl implements AttendanceMonthlyLockService {
    private final MonthlySummaryMapper summaryMapper;
    private final MonthlyLockOperationMapper operationMapper;
    private final AttendanceSummaryRecalculationService recalculationService;

    public AttendanceMonthlyLockServiceImpl(MonthlySummaryMapper summaryMapper,
                                            MonthlyLockOperationMapper operationMapper,
                                            AttendanceSummaryRecalculationService recalculationService) {
        this.summaryMapper = summaryMapper;
        this.operationMapper = operationMapper;
        this.recalculationService = recalculationService;
    }

    @Override
    @Transactional
    public void lock(Long employeeId, String summaryMonth, Long salaryBatchId, String requestId) {
        validateArguments(employeeId, summaryMonth, salaryBatchId, requestId);
        if (returnIfDuplicate(employeeId, summaryMonth, salaryBatchId, requestId, "LOCK")) {
            return;
        }
        MonthlySummary summary = requiredSummary(employeeId, summaryMonth);
        if ("LOCKED".equals(summary.getStatus())) {
            if (!Objects.equals(summary.getLockedBySalaryBatchId(), salaryBatchId)) {
                throw new BusinessException(2_07_008, "考勤月报已被其他薪资批次锁定");
            }
            recordOperation(employeeId, summaryMonth, salaryBatchId, requestId, "LOCK");
            return;
        }
        if (!"CONFIRMED".equals(summary.getStatus())) {
            throw new BusinessException(2_07_007, "只有已确认月报可以被薪资批次锁定");
        }
        recordOperation(employeeId, summaryMonth, salaryBatchId, requestId, "LOCK");
        if (summaryMapper.lockConfirmed(summary.getId(), salaryBatchId, LocalDateTime.now()) != 1) {
            MonthlySummary current = requiredSummary(employeeId, summaryMonth);
            if ("LOCKED".equals(current.getStatus())
                    && !Objects.equals(current.getLockedBySalaryBatchId(), salaryBatchId)) {
                throw new BusinessException(2_07_008, "考勤月报已被其他薪资批次锁定");
            }
            throw new BusinessException(2_07_007, "考勤月报状态已发生变化，请重试");
        }
    }

    @Override
    @Transactional
    public void unlock(Long employeeId, String summaryMonth, Long salaryBatchId, String requestId) {
        validateArguments(employeeId, summaryMonth, salaryBatchId, requestId);
        if (returnIfDuplicate(employeeId, summaryMonth, salaryBatchId, requestId, "UNLOCK")) {
            return;
        }
        MonthlySummary summary = requiredSummary(employeeId, summaryMonth);
        if ("CONFIRMED".equals(summary.getStatus()) && summary.getLockedBySalaryBatchId() == null) {
            long previousUnlocks = operationMapper.selectCount(new LambdaQueryWrapper<MonthlyLockOperation>()
                    .eq(MonthlyLockOperation::getEmployeeId, employeeId)
                    .eq(MonthlyLockOperation::getSummaryMonth, summaryMonth)
                    .eq(MonthlyLockOperation::getSalaryBatchId, salaryBatchId)
                    .eq(MonthlyLockOperation::getOperationType, "UNLOCK"));
            if (previousUnlocks == 0) {
                throw new BusinessException(2_07_007, "当前薪资批次未持有该考勤月报锁");
            }
            recordOperation(employeeId, summaryMonth, salaryBatchId, requestId, "UNLOCK");
            recalculationService.processPending(employeeId, summaryMonth);
            return;
        }
        if (!"LOCKED".equals(summary.getStatus())) {
            throw new BusinessException(2_07_007, "考勤月报当前未锁定");
        }
        if (!Objects.equals(summary.getLockedBySalaryBatchId(), salaryBatchId)) {
            throw new BusinessException(2_07_008, "只有持有锁的薪资批次可以解除月报锁定");
        }
        recordOperation(employeeId, summaryMonth, salaryBatchId, requestId, "UNLOCK");
        if (summaryMapper.unlockOwned(summary.getId(), salaryBatchId) != 1) {
            throw new BusinessException(2_07_007, "考勤月报锁定状态已发生变化，请重试");
        }
        recalculationService.processPending(employeeId, summaryMonth);
    }

    @Override
    @Transactional
    public void unlockIfOwned(Long employeeId, String summaryMonth, Long salaryBatchId, String requestId) {
        validateArguments(employeeId, summaryMonth, salaryBatchId, requestId);
        if (returnIfDuplicate(employeeId, summaryMonth, salaryBatchId, requestId, "UNLOCK")) {
            return;
        }
        MonthlySummary summary = summaryMapper.selectOne(new LambdaQueryWrapper<MonthlySummary>()
                .eq(MonthlySummary::getEmployeeId, employeeId)
                .eq(MonthlySummary::getSummaryMonth, summaryMonth));
        recordOperation(employeeId, summaryMonth, salaryBatchId, requestId, "UNLOCK");
        if (summary == null || !"LOCKED".equals(summary.getStatus())
                || !Objects.equals(summary.getLockedBySalaryBatchId(), salaryBatchId)) {
            return;
        }
        if (summaryMapper.unlockOwned(summary.getId(), salaryBatchId) != 1) {
            throw new BusinessException(2_07_007, "考勤月报锁定状态已发生变化，请重试");
        }
        recalculationService.processPending(employeeId, summaryMonth);
    }

    private boolean returnIfDuplicate(Long employeeId, String summaryMonth, Long salaryBatchId,
                                      String requestId, String operationType) {
        MonthlyLockOperation existing = operationMapper.selectOne(new LambdaQueryWrapper<MonthlyLockOperation>()
                .eq(MonthlyLockOperation::getRequestId, requestId));
        if (existing == null) {
            return false;
        }
        if (!Objects.equals(existing.getEmployeeId(), employeeId)
                || !Objects.equals(existing.getSummaryMonth(), summaryMonth)
                || !Objects.equals(existing.getSalaryBatchId(), salaryBatchId)
                || !Objects.equals(existing.getOperationType(), operationType)) {
            throw new BusinessException(2_07_007, "月报锁定请求幂等键已被其他操作使用");
        }
        return true;
    }

    private void recordOperation(Long employeeId, String summaryMonth, Long salaryBatchId,
                                 String requestId, String operationType) {
        MonthlyLockOperation operation = new MonthlyLockOperation();
        operation.setId(IdWorker.getId());
        operation.setRequestId(requestId);
        operation.setEmployeeId(employeeId);
        operation.setSummaryMonth(summaryMonth);
        operation.setSalaryBatchId(salaryBatchId);
        operation.setOperationType(operationType);
        operation.setProcessedTime(LocalDateTime.now());
        if (operationMapper.insertIgnore(operation) != 1
                && !returnIfDuplicate(employeeId, summaryMonth, salaryBatchId, requestId, operationType)) {
            throw new BusinessException(2_07_007, "月报锁定操作记录失败");
        }
    }

    private MonthlySummary requiredSummary(Long employeeId, String summaryMonth) {
        MonthlySummary summary = summaryMapper.selectOne(new LambdaQueryWrapper<MonthlySummary>()
                .eq(MonthlySummary::getEmployeeId, employeeId)
                .eq(MonthlySummary::getSummaryMonth, summaryMonth));
        if (summary == null) {
            throw new BusinessException(2_07_007, "考勤月报不存在");
        }
        return summary;
    }

    private void validateArguments(Long employeeId, String summaryMonth, Long salaryBatchId, String requestId) {
        try {
            YearMonth.parse(summaryMonth);
        } catch (DateTimeParseException | NullPointerException exception) {
            throw new BusinessException(2_07_007, "考勤月报月份格式不合法");
        }
        if (employeeId == null || salaryBatchId == null || requestId == null || requestId.isBlank()) {
            throw new BusinessException(2_07_007, "月报锁定参数不完整");
        }
    }
}
