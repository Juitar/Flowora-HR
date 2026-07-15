package com.flowora.hr.modules.salary.integration;

import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.process.dto.StartProcessRequest;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/** Adapts the salary module's start contract to the process module's public application service. */
@Component
public class ProcessSalaryApprovalGateway implements SalaryApprovalGateway {
    private final ProcessApplicationService processes;
    private final UserIdentityQueryService identities;

    public ProcessSalaryApprovalGateway(ProcessApplicationService processes,
                                        UserIdentityQueryService identities) {
        this.processes = processes;
        this.identities = identities;
    }

    @Override
    public SalaryApprovalStartResult start(SalaryApprovalStartRequest request) {
        UserIdentityQueryService.UserIdentity applicant = identities.findByUserId(request.applicantId())
                .orElseThrow(() -> new IllegalStateException("审批申请人账号不可用"));
        ProcessDetailVO detail = processes.start(new StartProcessRequest(
                request.processType(), request.businessModule(), request.businessId(), request.businessCode(),
                request.title(), request.callbackKey(), request.variables(), request.requestId(),
                request.submitRound(), null), principal(applicant));
        return new SalaryApprovalStartResult(Long.valueOf(detail.instanceId()), detail.status(), detail.version());
    }

    private AuthPrincipal principal(UserIdentityQueryService.UserIdentity identity) {
        return new AuthPrincipal(identity.userId(), identity.employeeId(), null, identity.displayName(), 0,
                List.of(), Set.of());
    }
}
