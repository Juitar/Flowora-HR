package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.salary.dto.SalaryCalculationCommand;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.service.SalaryCalculationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "flowora.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class SalaryCalculationRetryScheduler {
    private static final Logger LOG = LoggerFactory.getLogger(SalaryCalculationRetryScheduler.class);
    private final SalaryBatchMapper batchMapper;
    private final SalaryCalculationService calculationService;

    public SalaryCalculationRetryScheduler(SalaryBatchMapper batchMapper,
                                           SalaryCalculationService calculationService) {
        this.batchMapper = batchMapper;
        this.calculationService = calculationService;
    }

    @Scheduled(cron = "${flowora.salary.retry-cron:0 * * * * *}")
    public void retryDueBatches() {
        for (SalaryBatch batch : batchMapper.selectList(new LambdaQueryWrapper<SalaryBatch>()
                .eq(SalaryBatch::getStatus, "RETRYING")
                .le(SalaryBatch::getNextRetryTime, LocalDateTime.now())
                .lt(SalaryBatch::getRetryCount, 3)
                .orderByAsc(SalaryBatch::getNextRetryTime)
                .last("LIMIT 20"))) {
            try {
                calculationService.calculate(new SalaryCalculationCommand(batch.getId(), null, null,
                        "AUTO", null, UUID.randomUUID().toString()));
            } catch (RuntimeException exception) {
                LOG.warn("薪资批次自动重试未完成，batchId={}, failureType={}",
                        batch.getId(), exception.getClass().getSimpleName());
            }
        }
    }
}
