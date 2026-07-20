package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import com.flowora.hr.modules.permission.service.RoleUserResolver;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.port.ApprovalActorResolver;
import com.flowora.hr.modules.transfer.service.TransferApprovalApplicationService;
import com.flowora.hr.modules.transfer.vo.ApprovalContextVO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class TransferDepartmentManagerApprovalActorResolver implements ApprovalActorResolver {
    private final TransferApprovalApplicationService transfers;
    private final OrganizationApprovalQueryService organizations;
    private final UserIdentityQueryService identities;
    private final RoleUserResolver roleUsers;

    public TransferDepartmentManagerApprovalActorResolver(TransferApprovalApplicationService transfers,
                                                          OrganizationApprovalQueryService organizations,
                                                          UserIdentityQueryService identities,
                                                          RoleUserResolver roleUsers) {
        this.transfers = transfers;
        this.organizations = organizations;
        this.identities = identities;
        this.roleUsers = roleUsers;
    }

    @Override
    public boolean supports(ApproverSource source) {
        return source == ApproverSource.CURRENT_DEPARTMENT_MANAGER
                || source == ApproverSource.TARGET_DEPARTMENT_MANAGER;
    }

    @Override
    public List<ResolvedApprovalActor> resolveCandidates(ProcessInstance instance, ApprovalNodeDefinition node) {
        if (!"EMP_FLOW".equals(instance.getBusinessModule()) || instance.getBusinessId() == null) return List.of();
        ApprovalContextVO context = transfers.getApprovalContext(instance.getBusinessId());
        Long departmentId = node.approverSource() == ApproverSource.CURRENT_DEPARTMENT_MANAGER
                ? context.oldDepartmentId() : context.targetDepartmentId();
        if (departmentId == null) return List.of();
        if (node.approverSource() == ApproverSource.TARGET_DEPARTMENT_MANAGER) {
            List<ResolvedApprovalActor> managers = organizations.departmentManagerHierarchy(departmentId).stream()
                    .map(OrganizationApprovalQueryService.DepartmentManagerRef::managerEmployeeId)
                    .filter(java.util.Objects::nonNull)
                    .map(identities::findActiveByEmployeeId)
                    .flatMap(java.util.Optional::stream)
                    .findFirst()
                    .map(identity -> List.of(new ResolvedApprovalActor(
                            identity.userId(), identity.employeeId(), identity.displayName())))
                    .orElseGet(List::of);
            if (!managers.isEmpty()) return managers;
            RoleUserResolver.ResolvedRoleUser ceo = roleUsers.resolveUnique(
                    "CEO", "EMP_FLOW", null, LocalDateTime.now());
            return List.of(new ResolvedApprovalActor(ceo.userId(), ceo.employeeId(), ceo.displayName(),
                    "CEO", ceo.scopeType(), ceo.scopeDataVersion()));
        }
        Long managerEmployeeId = organizations.departmentManager(departmentId).managerEmployeeId();
        if (managerEmployeeId == null) return List.of();
        return identities.findActiveByEmployeeId(managerEmployeeId)
                .map(identity -> List.of(new ResolvedApprovalActor(
                        identity.userId(), identity.employeeId(), identity.displayName())))
                .orElseGet(List::of);
    }

}
