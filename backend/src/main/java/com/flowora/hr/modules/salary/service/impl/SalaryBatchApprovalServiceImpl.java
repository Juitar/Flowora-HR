package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.integration.SalaryApprovalGateway;
import com.flowora.hr.modules.salary.integration.SalaryApprovalStartRequest;
import com.flowora.hr.modules.salary.integration.SalaryApprovalStartResult;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.service.SalaryBatchApprovalService;
import com.flowora.hr.modules.salary.service.SalaryBatchStateMachine;
import com.flowora.hr.modules.salary.service.SalaryTechnicalException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class SalaryBatchApprovalServiceImpl implements SalaryBatchApprovalService {
    private final SalaryBatchMapper batchMapper;
    private final PayslipMapper payslipMapper;
    private final SalaryBatchStateMachine stateMachine;
    private final ObjectProvider<SalaryApprovalGateway> gatewayProvider;

    public SalaryBatchApprovalServiceImpl(SalaryBatchMapper batchMapper, PayslipMapper payslipMapper,
                                          SalaryBatchStateMachine stateMachine,
                                          ObjectProvider<SalaryApprovalGateway> gatewayProvider) {
        this.batchMapper = batchMapper;
        this.payslipMapper = payslipMapper;
        this.stateMachine = stateMachine;
        this.gatewayProvider = gatewayProvider;
    }

    @Override
    @Transactional
    public SalaryBatch submit(Long batchId, Long applicantId, Integer expectedVersion, String requestId) {
        if (batchId == null || applicantId == null || expectedVersion == null || requestId == null
                || requestId.isBlank() || requestId.length() > 64) {
            throw business("薪资批次提交审批参数不完整");
        }
        SalaryBatch batch = batchMapper.selectById(batchId);
        if (batch == null) throw business("薪资批次不存在");
        if ("APPROVING".equals(batch.getStatus())) return batch;
        if (!Objects.equals(batch.getVersion(), expectedVersion)) {
            throw new BusinessException(2_08_004, "薪资批次版本冲突");
        }
        List<Payslip> payslips = payslipMapper.selectList(new LambdaQueryWrapper<Payslip>()
                .eq(Payslip::getBatchId, batchId));
        if (payslips.isEmpty()) throw business("薪资批次没有工资条，不能提交审批");
        if (payslips.stream().anyMatch(item -> "ANOMALY".equals(item.getCalculationStatus()))) {
            throw business("薪资批次存在未处理的计算异常，不能提交审批");
        }
        int submitRound = (batch.getSubmitRound() == null ? 0 : batch.getSubmitRound()) + 1;
        SalaryApprovalGateway gateway = gatewayProvider.getIfAvailable();
        if (gateway == null) throw new SalaryTechnicalException("审批中心创建流程契约尚未装配");
        SalaryApprovalStartResult result;
        try {
            result = gateway.start(new SalaryApprovalStartRequest("SALARY_BATCH_APPROVAL", "SALARY",
                    batch.getId(), batch.getBusinessCode(), batch.getSalaryMonth() + "月薪资批次审批",
                    applicantId, "salaryBatchCallback", Map.of(), requestId, submitRound));
        } catch (BusinessException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new SalaryTechnicalException("审批中心创建薪资批次流程失败", exception);
        }
        if (result == null || result.processInstanceId() == null || !"RUNNING".equals(result.status())) {
            throw new SalaryTechnicalException("审批中心返回的流程实例不完整");
        }
        batch.setStatus(stateMachine.transition(batch.getStatus(), "SUBMIT"));
        batch.setProcessInstanceId(result.processInstanceId());
        batch.setSubmitRound(submitRound);
        batch.setSubmitterId(applicantId);
        batch.setSubmitTime(LocalDateTime.now());
        if (batchMapper.updateById(batch) != 1) {
            throw new BusinessException(2_08_004, "薪资批次版本冲突");
        }
        return batch;
    }

    private BusinessException business(String message) {
        return new BusinessException(2_08_001, message);
    }
}
