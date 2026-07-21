package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.integration.SalaryNotificationGateway;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.service.SalaryBatchLifecycleService;
import com.flowora.hr.modules.salary.service.SalaryBatchStateMachine;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class SalaryBatchLifecycleServiceImpl implements SalaryBatchLifecycleService {
    private static final Logger LOG = LoggerFactory.getLogger(SalaryBatchLifecycleServiceImpl.class);
    private final SalaryBatchMapper batchMapper;
    private final PayslipMapper payslipMapper;
    private final SalaryBatchStateMachine stateMachine;
    private final ObjectProvider<SalaryNotificationGateway> notificationGatewayProvider;

    public SalaryBatchLifecycleServiceImpl(SalaryBatchMapper batchMapper, PayslipMapper payslipMapper,
                                           SalaryBatchStateMachine stateMachine,
                                           ObjectProvider<SalaryNotificationGateway> notificationGatewayProvider) {
        this.batchMapper = batchMapper;
        this.payslipMapper = payslipMapper;
        this.stateMachine = stateMachine;
        this.notificationGatewayProvider = notificationGatewayProvider;
    }

    @Override
    @Transactional
    public SalaryBatch publish(Long batchId, Integer expectedVersion, LocalDateTime now) {
        SalaryBatch batch = requiredBatch(batchId);
        if ("PUBLISHED".equals(batch.getStatus())) {
            schedulePublishedNotifications(batchId, payslips(batchId));
            return batch;
        }
        checkVersion(batch, expectedVersion);
        String targetStatus = stateMachine.transition(batch.getStatus(), "PUBLISH");
        List<Payslip> payslips = payslips(batchId);
        if (payslips.isEmpty()) {
            throw new BusinessException(2_08_001, "薪资批次没有可发布的工资条");
        }
        if (payslips.stream().anyMatch(payslip -> "ANOMALY".equals(payslip.getCalculationStatus()))) {
            throw new BusinessException(2_08_001, "薪资批次存在未处理的计算异常，不能发布工资条");
        }
        for (Payslip payslip : payslips) {
            if (!"DRAFT".equals(payslip.getPublishStatus())
                    && !"PUBLISHED".equals(payslip.getPublishStatus())) {
                throw new BusinessException(2_08_001, "工资条状态不允许发布");
            }
            if ("DRAFT".equals(payslip.getPublishStatus())) {
                payslip.setPublishStatus("PUBLISHED");
                if (payslipMapper.updateById(payslip) != 1) {
                    throw new BusinessException(2_08_001, "工资条发布状态更新失败");
                }
            }
        }
        batch.setStatus(targetStatus);
        batch.setPublishTime(now);
        updateBatch(batch);
        schedulePublishedNotifications(batchId, payslips);
        return batch;
    }

    @Override
    @Transactional
    public SalaryBatch markPaid(Long batchId, String paymentReference, Long operatorId,
                                Integer expectedVersion, LocalDateTime now) {
        if (paymentReference == null || paymentReference.isBlank()) {
            throw new BusinessException(2_08_001, "支付流水号不能为空");
        }
        SalaryBatch batch = requiredBatch(batchId);
        checkVersion(batch, expectedVersion);
        batch.setStatus(stateMachine.transition(batch.getStatus(), "MARK_PAID"));
        batch.setPaymentReference(paymentReference);
        batch.setPaidOperatorId(operatorId);
        batch.setPaidTime(now);
        updateBatch(batch);
        return batch;
    }

    @Override
    @Transactional
    public SalaryBatch archive(Long batchId, Integer expectedVersion) {
        SalaryBatch batch = requiredBatch(batchId);
        if ("LOCKED".equals(batch.getStatus())) {
            return batch;
        }
        checkVersion(batch, expectedVersion);
        batch.setStatus(stateMachine.transition(batch.getStatus(), "ARCHIVE"));
        updateBatch(batch);
        return batch;
    }

    private SalaryBatch requiredBatch(Long batchId) {
        SalaryBatch batch = batchMapper.selectById(batchId);
        if (batch == null) {
            throw new BusinessException(2_08_001, "薪资批次不存在");
        }
        return batch;
    }

    private void checkVersion(SalaryBatch batch, Integer expectedVersion) {
        if (!Objects.equals(batch.getVersion(), expectedVersion)) {
            throw new BusinessException(2_08_001, "薪资批次已被其他操作更新");
        }
    }

    private void updateBatch(SalaryBatch batch) {
        if (batchMapper.updateById(batch) != 1) {
            throw new BusinessException(2_08_001, "薪资批次已被其他操作更新");
        }
    }

    private List<Payslip> payslips(Long batchId) {
        return payslipMapper.selectList(new LambdaQueryWrapper<Payslip>()
                .eq(Payslip::getBatchId, batchId)
                .eq(Payslip::getIsDeleted, 0));
    }

    private void schedulePublishedNotifications(Long batchId, List<Payslip> payslips) {
        Runnable action = () -> {
            SalaryNotificationGateway gateway = notificationGatewayProvider.getIfAvailable();
            if (gateway == null) return;
            try {
                gateway.sendPayslipsPublished(batchId, payslips.stream()
                        .map(payslip -> new SalaryNotificationGateway.PayslipPublishedRecipient(
                                payslip.getId(), payslip.getEmployeeId(), payslip.getSalaryMonth()))
                        .toList());
            } catch (RuntimeException exception) {
                LOG.warn("工资条发布通知失败，batchId={}, failureType={}",
                        batchId, exception.getClass().getSimpleName());
            }
        };
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
