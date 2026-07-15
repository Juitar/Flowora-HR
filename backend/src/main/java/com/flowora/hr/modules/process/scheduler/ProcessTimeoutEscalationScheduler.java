package com.flowora.hr.modules.process.scheduler;

import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import com.flowora.hr.modules.process.service.ProcessTimeoutEscalationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@ConditionalOnProperty(prefix = "process.timeout", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ProcessTimeoutEscalationScheduler {
    private static final Logger log = LoggerFactory.getLogger(ProcessTimeoutEscalationScheduler.class);

    private final ProcessTaskMapper taskMapper;
    private final ProcessTimeoutEscalationService escalationService;
    private final int batchSize;

    public ProcessTimeoutEscalationScheduler(ProcessTaskMapper taskMapper,
                                             ProcessTimeoutEscalationService escalationService,
                                             @Value("${process.timeout.batch-size:100}") int batchSize) {
        this.taskMapper = taskMapper;
        this.escalationService = escalationService;
        this.batchSize = Math.min(1000, Math.max(1, batchSize));
    }

    @Scheduled(initialDelayString = "${process.timeout.initial-delay-ms:30000}",
            fixedDelayString = "${process.timeout.scan-interval-ms:60000}")
    public void scan() {
        scanDueTasks(LocalDateTime.now());
    }

    int scanDueTasks(LocalDateTime scannedAt) {
        int escalated = 0;
        for (Long taskId : taskMapper.selectDueTaskIds(scannedAt, batchSize)) {
            try {
                if (escalationService.escalateDueTask(taskId, scannedAt)) escalated++;
            } catch (RuntimeException exception) {
                log.error("审批超时升级失败，taskId={}", taskId, exception);
            }
        }
        if (escalated > 0) log.info("审批超时扫描完成，升级任务数={}", escalated);
        return escalated;
    }
}
