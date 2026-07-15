package com.flowora.hr.modules.process.routing;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.port.ApprovalActorResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RoleBasedApprovalActorResolver implements ApprovalActorResolver {
    private final PermissionApplicationService permissions;
    private final UserIdentityQueryService identities;

    public RoleBasedApprovalActorResolver(PermissionApplicationService permissions,
                                          UserIdentityQueryService identities) {
        this.permissions = permissions;
        this.identities = identities;
    }

    @Override
    public boolean supports(ApproverSource source) {
        return source == ApproverSource.HR_SPECIALIST
                || source == ApproverSource.FINANCE_SPECIALIST
                || source == ApproverSource.CEO;
    }

    @Override
    public ResolvedApprovalActor resolve(ProcessInstance instance, ApprovalNodeDefinition node) {
        List<UserIdentityQueryService.UserIdentity> candidates = permissions
                .findUserIdsByRoleCode(roleCode(node.approverSource())).stream()
                .map(identities::findActiveByUserId)
                .flatMap(java.util.Optional::stream)
                .filter(identity -> !identity.userId().equals(instance.getApplicantUserId()))
                .toList();
        if (candidates.size() != 1) {
            throw new BusinessException(ProcessErrorCode.APPROVER_NOT_FOUND,
                    "审批角色必须配置且只能配置一名有效审批人：" + roleCode(node.approverSource()),
                    HttpStatus.CONFLICT);
        }
        UserIdentityQueryService.UserIdentity candidate = candidates.getFirst();
        return new ResolvedApprovalActor(candidate.userId(), candidate.employeeId(), candidate.displayName());
    }

    private String roleCode(ApproverSource source) {
        return switch (source) {
            case HR_SPECIALIST -> "HR_SPECIALIST";
            case FINANCE_SPECIALIST -> "FINANCE_SPECIALIST";
            case CEO -> "CEO";
            default -> throw new IllegalArgumentException("不支持的角色审批来源");
        };
    }
}
