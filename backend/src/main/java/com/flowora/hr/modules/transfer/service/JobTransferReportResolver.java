package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.EmployeeLifecycleSnapshot;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import com.flowora.hr.modules.permission.service.RoleUserResolver;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import com.flowora.hr.modules.transfer.vo.JobTransferReportCandidateVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class JobTransferReportResolver {
    private final EmployeeQueryService employees;
    private final OrganizationApprovalQueryService organizations;
    private final RoleUserResolver roleUsers;

    public JobTransferReportResolver(EmployeeQueryService employees, OrganizationApprovalQueryService organizations,
                                     RoleUserResolver roleUsers) {
        this.employees = employees;
        this.organizations = organizations;
        this.roleUsers = roleUsers;
    }

    public JobTransferReportCandidateVO resolve(Long targetDepartmentId, Long transferringEmployeeId) {
        boolean targetDepartmentHasEmployees = employees.hasActiveEmployeeInDepartment(targetDepartmentId, transferringEmployeeId);
        for (OrganizationApprovalQueryService.DepartmentManagerRef ref : organizations.departmentManagerHierarchy(targetDepartmentId)) {
            if (!targetDepartmentHasEmployees && targetDepartmentId.equals(ref.departmentId())) continue;
            Long managerEmployeeId = ref.managerEmployeeId();
            if (managerEmployeeId == null || managerEmployeeId.equals(transferringEmployeeId)) continue;
            EmployeeLifecycleSnapshot manager = employees.lifecycleSnapshot(managerEmployeeId);
            if (!active(manager)) continue;
            EmployeeSummary summary = employees.batchSummaries(List.of(managerEmployeeId), LocalDateTime.now()).get(managerEmployeeId);
            return new JobTransferReportCandidateVO(managerEmployeeId, manager.employeeNo(),
                    summary == null ? manager.employeeNo() : summary.name(), ref.departmentId());
        }
        return ceo();
    }

    private JobTransferReportCandidateVO ceo() {
        RoleUserResolver.ResolvedRoleUser ceo = roleUsers.resolveUnique("CEO", "EMP_FLOW", null, LocalDateTime.now());
        EmployeeLifecycleSnapshot employee = employees.lifecycleSnapshot(ceo.employeeId());
        if (!active(employee)) throw unavailable();
        return new JobTransferReportCandidateVO(ceo.employeeId(), employee.employeeNo(), ceo.displayName(), null);
    }

    private boolean active(EmployeeLifecycleSnapshot employee) {
        return employee.status() != null && (employee.status() == 1 || employee.status() == 2);
    }

    private BusinessException unavailable() {
        return new BusinessException(TransferErrorCode.STATE_INVALID, "未找到可用的新汇报人，请配置目标部门或上级部门负责人");
    }
}
