package com.flowora.hr.modules.process.port;

import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;

public interface ApprovalActorResolver {
    boolean supports(ApproverSource source);
    ResolvedApprovalActor resolve(ProcessInstance instance, ApprovalNodeDefinition node);

    record ResolvedApprovalActor(Long userId, Long employeeId, String displayName) {
    }
}
