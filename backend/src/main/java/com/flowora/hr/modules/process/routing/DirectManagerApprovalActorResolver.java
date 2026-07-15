package com.flowora.hr.modules.process.routing;

import com.flowora.hr.modules.employee.service.EmployeeDirectoryService;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.port.ApprovalActorResolver;
import org.springframework.stereotype.Component;

@Component
public class DirectManagerApprovalActorResolver implements ApprovalActorResolver {
    private final EmployeeDirectoryService employeeDirectoryService;

    public DirectManagerApprovalActorResolver(EmployeeDirectoryService employeeDirectoryService) {
        this.employeeDirectoryService = employeeDirectoryService;
    }

    @Override
    public boolean supports(ApproverSource source) {
        return source == ApproverSource.DIRECT_MANAGER;
    }

    @Override
    public ResolvedApprovalActor resolve(ProcessInstance instance, ApprovalNodeDefinition node) {
        EmployeeDirectoryService.ApprovalCandidate candidate =
                employeeDirectoryService.resolveDirectManager(instance.getApplicantEmployeeId());
        return candidate == null ? null
                : new ResolvedApprovalActor(candidate.userId(), candidate.employeeId(), candidate.displayName());
    }
}
