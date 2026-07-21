package com.flowora.hr.modules.attendance.integration;

import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.process.dto.StartProcessCommand;
import com.flowora.hr.modules.process.dto.ProcessRoutingContext;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ProcessAttendanceApprovalGateway implements AttendanceApprovalGateway {
    private final ProcessApplicationService processes;
    private final UserIdentityQueryService identities;

    public ProcessAttendanceApprovalGateway(ProcessApplicationService processes,
                                            UserIdentityQueryService identities) {
        this.processes = processes;
        this.identities = identities;
    }

    @Override
    public AttendanceApprovalStartResult start(AttendanceApprovalStartRequest request) {
        UserIdentityQueryService.UserIdentity applicant = identities.findByUserId(request.applicantId())
                .orElseThrow(() -> new IllegalStateException("审批申请人账号不可用"));
        ProcessDetailVO detail = processes.start(new StartProcessCommand(
                request.processType(), request.businessModule(), request.businessId(), request.businessCode(),
                request.title(), request.callbackKey(), request.variables(), request.requestId(),
                request.submitRound(), routingContext(request)), principal(applicant));
        return new AttendanceApprovalStartResult(Long.valueOf(detail.instanceId()), detail.status(), detail.version());
    }

    private ProcessRoutingContext routingContext(AttendanceApprovalStartRequest request) {
        if (!"LEAVE_APPROVAL".equals(request.processType())) return null;
        Map<String, Object> variables = request.variables();
        Object duration = variables.get("duration");
        BigDecimal days = duration instanceof BigDecimal decimal ? decimal
                : duration == null ? null : new BigDecimal(String.valueOf(duration));
        Object leaveType = variables.get("leaveType");
        return new ProcessRoutingContext(leaveType == null ? null : String.valueOf(leaveType), days, null, null);
    }

    private AuthPrincipal principal(UserIdentityQueryService.UserIdentity identity) {
        return new AuthPrincipal(identity.userId(), identity.employeeId(), null, identity.displayName(), 0,
                List.of(), Set.of());
    }
}
