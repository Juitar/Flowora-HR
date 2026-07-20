package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.organization.service.PositionService;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CeoEmploymentGuard {
    private static final String CEO = "CEO";
    private static final String MESSAGE = "CEO 职位不支持办理入职/离职，请联系系统管理员调整组织与权限配置。";

    private final PositionService positions;
    private final PermissionApplicationService permissions;
    private final UserIdentityQueryService identities;
    private final EmployeeQueryService employees;

    public void assertOnboardingAllowed(Long positionId) {
        if (positionId != null && CEO.equalsIgnoreCase(positions.get(positionId).name().trim())) throw forbidden();
    }

    public void assertResignationAllowed(Long employeeId) {
        if (isCeoEmployee(employeeId)) throw forbidden();
    }

    public boolean isCeoEmployee(Long employeeId) {
        boolean ceoRole = identities.findActiveByEmployeeId(employeeId)
                .map(identity -> permissions.findUserIdsByRoleCode(CEO).contains(identity.userId()))
                .orElse(false);
        if (ceoRole) return true;
        return employees.batchSummaries(java.util.Set.of(employeeId), java.time.LocalDateTime.now())
                .get(employeeId) instanceof com.flowora.hr.modules.organization.integration.EmployeeSummary summary
                && CEO.equalsIgnoreCase(summary.positionName() == null ? "" : summary.positionName().trim());
    }

    private BusinessException forbidden() {
        return new BusinessException(TransferErrorCode.CEO_OPERATION_FORBIDDEN, MESSAGE);
    }
}
