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

    public ResolvedApprovalActor resolve(ProcessInstance instance, ApprovalNodeDefinition node) {
        ApprovalActorResolver resolver = resolvers.stream()
                .filter(item -> item.supports(node.approverSource()))
                .findFirst().orElseThrow(this::unavailable);
        ResolvedApprovalActor actor = resolver.resolve(instance, node);
        if (actor == null || actor.userId() == null || actor.employeeId() == null) {
            throw new BusinessException(ProcessErrorCode.APPROVER_NOT_FOUND,
                    "审批节点缺少有效审批人，请配置对应的部门主管、直属上级或角色账号：" + node.name(), HttpStatus.CONFLICT);
        }
        if (actor.userId().equals(instance.getApplicantUserId())) {
            throw new BusinessException(ProcessErrorCode.OPERATION_FORBIDDEN,
                    "申请人不能审批自己的申请", HttpStatus.CONFLICT);
        }
        return actor;
    }

    private BusinessException unavailable() {
        return new BusinessException(ProcessErrorCode.PROCESS_TYPE_UNAVAILABLE,
                "流程依赖的审批人解析器尚未接入", HttpStatus.SERVICE_UNAVAILABLE);
    }
}
