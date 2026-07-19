package com.flowora.hr.modules.process.routing;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ProcessDefinition;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.port.ApprovalActorResolver;
import com.flowora.hr.modules.process.port.ApprovalActorResolver.ResolvedApprovalActor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProcessRoutingService {
    private final List<ApprovalActorResolver> resolvers;

    public ProcessRoutingService(List<ApprovalActorResolver> resolvers) {
        this.resolvers = List.copyOf(resolvers);
    }

    public void ensureRouteAvailable(ProcessDefinition definition) {
        if (!isRouteAvailable(definition)) throw unavailable();
    }

    public boolean isRouteAvailable(ProcessDefinition definition) {
        return definition.nodes().stream()
                .allMatch(node -> resolvers.stream().anyMatch(item -> item.supports(node.approverSource())));
    }

    public ResolvedApprovalRoute resolve(ProcessInstance instance, ApprovalNodeDefinition node) {
        ApprovalActorResolver resolver = resolvers.stream()
                .filter(item -> item.supports(node.approverSource()))
                .findFirst().orElseThrow(this::unavailable);
        List<ResolvedApprovalActor> candidates = resolver.resolveCandidates(instance, node).stream()
                .filter(actor -> actor != null && actor.userId() != null && actor.employeeId() != null)
                .filter(actor -> !actor.userId().equals(instance.getApplicantUserId()))
                .distinct()
                .toList();
        if (candidates.isEmpty()) {
            throw new BusinessException(ProcessErrorCode.APPROVER_NOT_FOUND,
                    "No eligible approver remains after applying role, scope, and self-review rules: "
                            + node.name(), HttpStatus.CONFLICT);
        }
        return new ResolvedApprovalRoute(resolver.requiresClaim(), candidates);
    }

    private BusinessException unavailable() {
        return new BusinessException(ProcessErrorCode.PROCESS_TYPE_UNAVAILABLE,
                "The required approval actor resolver is unavailable", HttpStatus.SERVICE_UNAVAILABLE);
    }

    public record ResolvedApprovalRoute(boolean requiresClaim, List<ResolvedApprovalActor> candidates) {
        public ResolvedApprovalRoute {
            candidates = List.copyOf(candidates);
        }
    }
}
