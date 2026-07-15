package com.flowora.hr.modules.attendance.integration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.process.dto.ProcessRoutingContext;
import com.flowora.hr.modules.process.dto.StartProcessRequest;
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
    private final ObjectMapper objectMapper;

    public ProcessAttendanceApprovalGateway(ProcessApplicationService processes,
                                            UserIdentityQueryService identities,
                                            ObjectMapper objectMapper) {
        this.processes = processes;
        this.identities = identities;
        this.objectMapper = objectMapper;
    }

    @Override
    public AttendanceApprovalStartResult start(AttendanceApprovalStartRequest request) {
        UserIdentityQueryService.UserIdentity applicant = identities.findByUserId(request.applicantId())
                .orElseThrow(() -> new IllegalStateException("审批申请人账号不可用"));
        ProcessDetailVO detail = processes.start(new StartProcessRequest(
                request.processType(), request.businessCode(), request.title(), summary(request.variables()),
                request.requestId(), routingContext(request)), principal(applicant));
        return new AttendanceApprovalStartResult(Long.valueOf(detail.instanceId()), detail.status(), detail.version());
    }

    private ProcessRoutingContext routingContext(AttendanceApprovalStartRequest request) {
        if (!"LEAVE_APPROVAL".equals(request.processType())) {
            return null;
        }
        Object duration = request.variables().get("duration");
        BigDecimal days = duration instanceof BigDecimal value ? value
                : duration == null ? null : new BigDecimal(String.valueOf(duration));
        Object leaveType = request.variables().get("leaveType");
        return new ProcessRoutingContext(leaveType == null ? null : String.valueOf(leaveType), days, null, null);
    }

    private String summary(Map<String, Object> variables) {
        try {
            return objectMapper.writeValueAsString(variables);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("审批业务摘要序列化失败", exception);
        }
    }

    private AuthPrincipal principal(UserIdentityQueryService.UserIdentity identity) {
        return new AuthPrincipal(identity.userId(), identity.employeeId(), null, identity.displayName(), 0,
                List.of(), Set.of());
    }
}
