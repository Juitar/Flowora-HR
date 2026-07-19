package com.flowora.hr.modules.process.routing;

import com.flowora.hr.modules.permission.service.RoleUserResolver;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.port.ApprovalActorResolver;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class RoleBasedApprovalActorResolver implements ApprovalActorResolver {
    private final RoleUserResolver roleUsers;

    public RoleBasedApprovalActorResolver(RoleUserResolver roleUsers) {
        this.roleUsers = roleUsers;
    }

    @Override
    public boolean supports(ApproverSource source) {
        return source == ApproverSource.HR_SPECIALIST
                || source == ApproverSource.FINANCE_SPECIALIST
                || source == ApproverSource.CEO;
    }

    @Override
    public List<ResolvedApprovalActor> resolveCandidates(ProcessInstance instance, ApprovalNodeDefinition node) {
        String roleCode = roleCode(node.approverSource());
        return roleUsers.resolveCandidates(roleCode, instance.getBusinessModule(), null,
                        instance.getApplicantEmployeeId(), "process:task:approve", LocalDateTime.now())
                .stream()
                .map(candidate -> new ResolvedApprovalActor(candidate.userId(), candidate.employeeId(),
                        candidate.displayName(), roleCode, candidate.scopeType(), candidate.scopeDataVersion()))
                .toList();
    }

    @Override
    public boolean requiresClaim() {
        return true;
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
