package com.flowora.hr.modules.employee.service.impl;

import com.flowora.hr.modules.employee.mapper.EmployeeDirectoryMapper;
import com.flowora.hr.modules.employee.service.EmployeeDirectoryService;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import org.springframework.stereotype.Service;

@Service
public class EmployeeDirectoryServiceImpl implements EmployeeDirectoryService {
    private final EmployeeDirectoryMapper directoryMapper;
    private final UserIdentityQueryService userIdentityQueryService;

    public EmployeeDirectoryServiceImpl(EmployeeDirectoryMapper directoryMapper,
                                        UserIdentityQueryService userIdentityQueryService) {
        this.directoryMapper = directoryMapper;
        this.userIdentityQueryService = userIdentityQueryService;
    }

    @Override
    public ApprovalCandidate resolveDirectManager(Long employeeId) {
        if (employeeId == null) return null;
        Long managerEmployeeId = directoryMapper.selectDirectManagerEmployeeId(employeeId);
        if (managerEmployeeId == null) return null;
        return userIdentityQueryService.findActiveByEmployeeId(managerEmployeeId)
                .map(identity -> new ApprovalCandidate(identity.userId(), identity.employeeId(),
                        identity.displayName()))
                .orElse(null);
    }
}
