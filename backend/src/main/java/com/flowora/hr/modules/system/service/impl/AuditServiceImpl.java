package com.flowora.hr.modules.system.service.impl;

import com.flowora.hr.modules.system.entity.SystemAuditLog;
import com.flowora.hr.modules.system.mapper.SystemAuditLogMapper;
import com.flowora.hr.modules.system.service.AuditEvent;
import com.flowora.hr.modules.system.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service @RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {
    private final SystemAuditLogMapper mapper;
    @Override @Async public void record(AuditEvent event) {
        SystemAuditLog log = new SystemAuditLog();
        log.setOperatorUserId(event.operatorUserId()); log.setModule(event.module()); log.setOperation(event.operation());
        log.setBusinessType(event.businessType()); log.setBusinessId(event.businessId()); log.setRequestId(event.requestId());
        log.setOldValue(mask(event.oldValue())); log.setNewValue(mask(event.newValue())); log.setOperationStatus(event.status()); log.setErrorMessage(event.errorMessage());
        mapper.insert(log);
    }
    private String mask(String value) { return value == null ? null : value.replaceAll("(?i)(password|token|idCard|bankCard)\\s*[:=]\\s*[^,} ]+", "$1=***"); }
}
