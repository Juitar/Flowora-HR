package com.flowora.hr.modules.system.service;

public record AuditEvent(Long operatorUserId, String module, String operation, String businessType, Long businessId,
                         String requestId, String oldValue, String newValue, String status, String errorMessage) { }
