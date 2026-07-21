package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.transfer.vo.ApprovalTimelineItem;

import java.util.List;
import java.util.Map;

/**
 * Caller-side contract for the approval centre. The implementation belongs to
 * the approval module and must preserve request-id idempotency.
 */
public interface ApprovalGateway {
    ApprovalStartResult start(ApprovalStartCommand command);

    void cancel(Long processInstanceId, String requestId);

    void urge(Long processInstanceId, String requestId);

    default void escalate(Long processInstanceId, String requestId) {
    }

    List<ApprovalTimelineItem> timeline(Long processInstanceId);

    default List<ApprovalTimelineItem> timeline(Long processInstanceId, Long applicantId) {
        return timeline(processInstanceId);
    }

    ApprovalRuntime runtime(Long processInstanceId);

    default String status(Long processInstanceId, Long applicantId) {
        return null;
    }

    default ApprovalRuntime runtime(Long processInstanceId, Long applicantId) {
        return runtime(processInstanceId);
    }

    record ApprovalStartCommand(
            String processType,
            String businessModule,
            Long businessId,
            String businessCode,
            String title,
            Long applicantId,
            Long applicantEmployeeId,
            String callbackKey,
            Map<String, Object> variables,
            Integer submitRound,
            String requestId) {
        public ApprovalStartCommand {
            variables = variables == null ? Map.of() : Map.copyOf(variables);
            submitRound = submitRound == null ? 1 : submitRound;
        }
    }

    record ApprovalStartResult(Long processInstanceId, String status, String currentNodeName, Integer version) {
    }

    record ApprovalRuntime(String currentNodeName, String currentApproverName, boolean firstTaskProcessed) {
    }
}
