package com.flowora.hr.modules.process.port;

import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;

import java.util.List;

public interface ApprovalActorResolver {
    boolean supports(ApproverSource source);
    List<ResolvedApprovalActor> resolveCandidates(ProcessInstance instance, ApprovalNodeDefinition node);

    default ResolvedApprovalActor resolve(ProcessInstance instance, ApprovalNodeDefinition node) {
        List<ResolvedApprovalActor> candidates = resolveCandidates(instance, node);
        return candidates.isEmpty() ? null : candidates.getFirst();
    }

    default boolean requiresClaim() {
        return false;
    }

    record ResolvedApprovalActor(Long userId, Long employeeId, String displayName,
                                 String roleCode, String scopeType, int scopeDataVersion) {
        public ResolvedApprovalActor(Long userId, Long employeeId, String displayName) {
            this(userId, employeeId, displayName, null, null, 0);
        }
    }
}
