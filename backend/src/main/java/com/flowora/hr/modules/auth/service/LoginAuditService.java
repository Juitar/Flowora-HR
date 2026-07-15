package com.flowora.hr.modules.auth.service;

public interface LoginAuditService {
    void record(Long userId, String employeeNo, String ip, String userAgent, String result, String failReason);
}
