package com.flowora.hr.modules.auth.service.impl;

import com.flowora.hr.modules.auth.entity.SysLoginLog;
import com.flowora.hr.modules.auth.mapper.SysLoginLogMapper;
import com.flowora.hr.modules.auth.service.LoginAuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class LoginAuditServiceImpl implements LoginAuditService {
    private final SysLoginLogMapper loginLogMapper;

    public LoginAuditServiceImpl(SysLoginLogMapper loginLogMapper) {
        this.loginLogMapper = loginLogMapper;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long userId, String employeeNo, String ip, String userAgent, String result, String failReason) {
        SysLoginLog log = new SysLoginLog();
        log.setUserId(userId);
        log.setEmployeeNo(limit(employeeNo, 32));
        log.setLoginIp(limit(ip, 64));
        log.setUserAgent(limit(userAgent, 255));
        log.setLoginResult(result);
        log.setFailReason(limit(failReason, 255));
        log.setLoginTime(LocalDateTime.now());
        loginLogMapper.insert(log);
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
