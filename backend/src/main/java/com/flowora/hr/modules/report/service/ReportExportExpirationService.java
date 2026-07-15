package com.flowora.hr.modules.report.service;

import com.flowora.hr.modules.report.mapper.ReportExportTaskMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@ConditionalOnProperty(name = "flowora.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class ReportExportExpirationService {
    private final ReportExportTaskMapper taskMapper;

    public ReportExportExpirationService(ReportExportTaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    @Scheduled(cron = "${flowora.report.export-expire-cron:0 30 3 * * *}",
            zone = "${flowora.scheduling.zone:Asia/Shanghai}")
    @Transactional
    public void expireDue() {
        expireDue(LocalDateTime.now());
    }

    @Transactional
    public int expireDue(LocalDateTime now) {
        if (now == null) {
            throw new IllegalArgumentException("now must not be null");
        }
        return taskMapper.expireDue(now);
    }
}
