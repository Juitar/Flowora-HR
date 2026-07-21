package com.flowora.hr.modules.process.routing;

import com.flowora.hr.modules.employee.service.EmployeeDirectoryService;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.port.ApprovalActorResolver;
import com.flowora.hr.modules.transfer.service.TransferApprovalApplicationService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DirectManagerApprovalActorResolver implements ApprovalActorResolver {
    private final EmployeeDirectoryService employeeDirectoryService;
    private final TransferApprovalApplicationService transfers;

    public DirectManagerApprovalActorResolver(EmployeeDirectoryService employeeDirectoryService,
                                              TransferApprovalApplicationService transfers) {
        this.employeeDirectoryService = employeeDirectoryService;
        this.transfers = transfers;
    }

    @Override
    public boolean supports(ApproverSource source) {
        return source == ApproverSource.DIRECT_MANAGER;
    }

    @Override
    public List<ResolvedApprovalActor> resolveCandidates(ProcessInstance instance, ApprovalNodeDefinition node) {
        Long subjectEmployeeId = instance.getApplicantEmployeeId();
        if ("EMP_FLOW".equals(instance.getBusinessModule()) && instance.getBusinessId() != null) {
            subjectEmployeeId = transfers.getApprovalContext(instance.getBusinessId()).targetEmployeeId();
        }
        EmployeeDirectoryService.ApprovalCandidate candidate =
                employeeDirectoryService.resolveDirectManager(subjectEmployeeId);
        return candidate == null ? List.of() : List.of(
                new ResolvedApprovalActor(candidate.userId(), candidate.employeeId(), candidate.displayName()));
    }
}
