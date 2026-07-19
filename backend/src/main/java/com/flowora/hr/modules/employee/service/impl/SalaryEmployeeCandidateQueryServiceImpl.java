package com.flowora.hr.modules.employee.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.employee.mapper.EmployeeMapper;
import com.flowora.hr.modules.employee.service.SalaryEmployeeCandidateQueryService;
import com.flowora.hr.modules.employee.vo.SalaryEmployeeCandidateVO;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.model.PermissionErrorCode;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Salary-module contract: resolve salary permission before reading a minimal employee projection. */
@Service
public class SalaryEmployeeCandidateQueryServiceImpl implements SalaryEmployeeCandidateQueryService {
    private static final List<String> PERMISSIONS = List.of("salary:batch:create", "salary:account:manage");
    private static final Set<String> SUPPORTED_SCOPES = Set.of("ALL", "SALARY_RELATED", "DEPARTMENT", "DEPARTMENT_AND_DESCENDANTS");

    private final CurrentUserProvider currentUsers;
    private final DataScopeApplicationService dataScopes;
    private final EmployeeMapper employeeMapper;

    public SalaryEmployeeCandidateQueryServiceImpl(CurrentUserProvider currentUsers,
                                                    DataScopeApplicationService dataScopes,
                                                    EmployeeMapper employeeMapper) {
        this.currentUsers = currentUsers;
        this.dataScopes = dataScopes;
        this.employeeMapper = employeeMapper;
    }

    @Override
    public PageResult<SalaryEmployeeCandidateVO> salaryCandidates(String keyword, List<Long> departmentIds,
                                                                    long page, long pageSize) {
        if (page < 1 || pageSize < 1 || pageSize > 200) {
            throw new BusinessException(PermissionErrorCode.FORBIDDEN, "Invalid paging parameters", HttpStatus.BAD_REQUEST);
        }
        DataScopeContext scope = salaryScope();
        List<Long> scopedDepartments = scopedDepartments(departmentIds, scope);

        IPage<SalaryEmployeeCandidateVO> result = employeeMapper.selectSalaryEmployeeCandidates(
                new Page<>(page, pageSize), keyword, scopedDepartments);
        return new PageResult<>(result.getTotal(), page, pageSize, result.getRecords());
    }

    private DataScopeContext salaryScope() {
        CurrentUser current = currentUsers.currentUser();
        if (current == null || current.userId() == null || current.employeeId() == null) throw forbidden();
        String permission = PERMISSIONS.stream()
                .filter(current::hasAuthority)
                .findFirst()
                .orElseThrow(this::forbidden);
        DataScopeContext scope = dataScopes.resolve(new DataScopeResolveRequest(
                current.userId(), current.employeeId(), "SALARY", permission, null, null, null,
                "salary-candidates-" + UUID.randomUUID()));
        if (!scope.allowed() || !SUPPORTED_SCOPES.contains(scope.scopeType())) throw forbidden();
        return scope;
    }

    private List<Long> scopedDepartments(List<Long> requested, DataScopeContext scope) {
        List<Long> filters = requested == null ? List.of() : requested.stream().distinct().toList();
        if (filters.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new BusinessException(PermissionErrorCode.FORBIDDEN, "Invalid department scope", HttpStatus.BAD_REQUEST);
        }
        if ("DEPARTMENT".equals(scope.scopeType()) || "DEPARTMENT_AND_DESCENDANTS".equals(scope.scopeType())) {
            if (filters.isEmpty()) return scope.departmentIds().stream().sorted().toList();
            if (!scope.departmentIds().containsAll(filters)) throw forbidden();
        }
        return filters;
    }

    private BusinessException forbidden() {
        return new BusinessException(PermissionErrorCode.FORBIDDEN, "Access to salary employee candidates is denied", HttpStatus.FORBIDDEN);
    }
}
