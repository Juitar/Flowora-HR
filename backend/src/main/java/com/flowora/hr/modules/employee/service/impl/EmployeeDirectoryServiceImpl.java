package com.flowora.hr.modules.employee.service.impl;

import com.flowora.hr.modules.employee.mapper.EmployeeDirectoryMapper;
import com.flowora.hr.modules.employee.service.EmployeeDirectoryService;
import org.springframework.stereotype.Service;

@Service
public class EmployeeDirectoryServiceImpl implements EmployeeDirectoryService {
    private final EmployeeDirectoryMapper directoryMapper;

    public EmployeeDirectoryServiceImpl(EmployeeDirectoryMapper directoryMapper) {
        this.directoryMapper = directoryMapper;
    }

    @Override
    public ApprovalCandidate resolveDirectManager(Long employeeId) {
        return employeeId == null ? null : directoryMapper.selectDirectManager(employeeId);
    }
}
