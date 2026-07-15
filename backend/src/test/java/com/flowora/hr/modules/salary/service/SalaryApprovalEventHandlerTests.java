package com.flowora.hr.modules.salary.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.event.SalaryApprovalCompletedEvent;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryCallbackEventConsumptionMapper;
import com.flowora.hr.modules.salary.service.impl.SalaryApprovalEventHandlerImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SalaryApprovalEventHandlerTests {
    @Test
    void preservesCancelledResultWhileMappingBatchToRejected() {
        SalaryBatchMapper batches = mock(SalaryBatchMapper.class);
        SalaryCallbackEventConsumptionMapper consumptions = mock(SalaryCallbackEventConsumptionMapper.class);
        SalaryBatch batch = new SalaryBatch();
        batch.setStatus("APPROVING");
        batch.setBusinessCode("SAL001");
        batch.setProcessInstanceId(10L);
        when(batches.selectById(1L)).thenReturn(batch);
        when(consumptions.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(batches.updateById(batch)).thenReturn(1);
        var event = SalaryApprovalCompletedEvent.builder().eventId("evt-1").batchId(1L)
                .processInstanceId(10L).processType("SALARY_BATCH_APPROVAL").businessModule("SALARY")
                .businessCode("SAL001").result("CANCELLED").callbackKey("salaryBatchCallback")
                .reason("申请人撤回").occurredAt(LocalDateTime.of(2026, 7, 14, 15, 0)).build();

        SalaryBatch result = new SalaryApprovalEventHandlerImpl(batches, consumptions, new SalaryBatchStateMachine())
                .handle(event);

        assertEquals("REJECTED", result.getStatus());
        assertEquals("CANCELLED", result.getLastApprovalResult());
    }
}
