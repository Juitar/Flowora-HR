package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryCallbackEventConsumption;
import com.flowora.hr.modules.salary.event.SalaryApprovalCompletedEvent;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryCallbackEventConsumptionMapper;
import com.flowora.hr.modules.salary.service.SalaryApprovalEventHandler;
import com.flowora.hr.modules.salary.service.SalaryBatchStateMachine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SalaryApprovalEventHandlerImpl implements SalaryApprovalEventHandler {
    private final SalaryBatchMapper batchMapper;
    private final SalaryCallbackEventConsumptionMapper consumptionMapper;
    private final SalaryBatchStateMachine stateMachine;

    public SalaryApprovalEventHandlerImpl(SalaryBatchMapper batchMapper,
                                          SalaryCallbackEventConsumptionMapper consumptionMapper,
                                          SalaryBatchStateMachine stateMachine) {
        this.batchMapper = batchMapper;
        this.consumptionMapper = consumptionMapper;
        this.stateMachine = stateMachine;
    }

    @Override
    @Transactional
    public SalaryBatch handle(SalaryApprovalCompletedEvent event) {
        validateEnvelope(event);
        SalaryBatch batch = requireBatch(event.getBatchId());
        if (consumptionMapper.selectCount(new LambdaQueryWrapper<SalaryCallbackEventConsumption>()
                .eq(SalaryCallbackEventConsumption::getEventId, event.getEventId())) > 0) {
            return batch;
        }
        if (!event.getProcessInstanceId().equals(batch.getProcessInstanceId())
                || !event.getBusinessCode().equals(batch.getBusinessCode())) {
            throw new BusinessException(2_08_001, "审批事件与薪资批次不匹配");
        }
        String eventName = stateMachine.approvalEvent(event.getResult());
        batch.setStatus(stateMachine.transition(batch.getStatus(), eventName));
        batch.setLastApprovalResult(event.getResult());
        batch.setLastApprovalReason(event.getReason());
        batch.setLastApprovalTime(event.getOccurredAt());
        batch.setApproveTime(event.getOccurredAt());
        SalaryCallbackEventConsumption consumption = new SalaryCallbackEventConsumption();
        consumption.setEventId(event.getEventId());
        consumption.setProcessInstanceId(event.getProcessInstanceId());
        consumption.setBatchId(event.getBatchId());
        consumption.setProcessedTime(event.getOccurredAt());
        consumptionMapper.insert(consumption);
        if (batchMapper.updateById(batch) != 1) {
            throw new BusinessException(2_08_004, "薪资批次版本冲突，请重试");
        }
        return batch;
    }

    private SalaryBatch requireBatch(Long batchId) {
        SalaryBatch batch = batchMapper.selectById(batchId);
        if (batch == null) throw new BusinessException(2_08_001, "薪资批次不存在");
        return batch;
    }

    private void validateEnvelope(SalaryApprovalCompletedEvent event) {
        if (event == null || event.getEventId() == null || event.getEventId().isBlank()
                || event.getProcessInstanceId() == null || event.getBatchId() == null
                || event.getBusinessCode() == null || event.getOccurredAt() == null
                || !"SALARY_BATCH_APPROVAL".equals(event.getProcessType())
                || !"SALARY".equals(event.getBusinessModule())
                || !"salaryBatchCallback".equals(event.getCallbackKey())) {
            throw new BusinessException(2_08_001, "薪资审批完成事件不合法");
        }
    }
}
