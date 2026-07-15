package com.flowora.hr.modules.process.definition;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.dto.ProcessRoutingContext;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class ProcessDefinitionRegistry {
    private final Map<String, ProcessDefinition> definitions;
    private final Map<String, ProcessDefinition> publishedDefinitions;

    public ProcessDefinitionRegistry() {
        definitions = new LinkedHashMap<>();
        publishedDefinitions = new LinkedHashMap<>();
        registerPublished(definition("CHECKIN_FIX_APPROVAL", "补卡审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER)));
        registerPublished(definition("OVERTIME_APPROVAL", "加班审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER)));
        registerPublished(definition("LEAVE_APPROVAL", "请假审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER)));
        registerPublished(definition("ONBOARD_APPROVAL", "入职审批", true,
                node("DEPARTMENT_MANAGER", "用人部门主管审批", ApproverSource.TARGET_DEPARTMENT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST)));
        registerPublished(definition("REGULAR_APPROVAL", "转正审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST)));
        registerPublished(definition("TRANSFER_APPROVAL", "调岗审批", true,
                node("CURRENT_MANAGER", "原部门主管审批", ApproverSource.CURRENT_DEPARTMENT_MANAGER),
                node("TARGET_MANAGER", "新部门主管审批", ApproverSource.TARGET_DEPARTMENT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST)));
        registerPublished(definition("RESIGN_APPROVAL", "离职审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST),
                node("CEO_REVIEW", "CEO终审", ApproverSource.CEO)));
        registerPublished(definition("SALARY_BATCH_APPROVAL", "薪资批次审批", true,
                node("FINANCE_REVIEW", "财务专员审批", ApproverSource.FINANCE_SPECIALIST),
                node("CEO_REVIEW", "CEO终审", ApproverSource.CEO)));

        // Existing instances keep their original type until their lifecycle completes.
        register(definition("ATTENDANCE_CORRECTION", "补卡审批", false,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER)));
        register(definition("SHORT_LEAVE", "短期请假审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER)));
        register(definition("LONG_LEAVE", "多级请假审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST),
                node("CEO_REVIEW", "CEO终审", ApproverSource.CEO)));
        register(definition("ONBOARDING", "入职审批", true,
                node("DEPARTMENT_MANAGER", "用人部门主管审批", ApproverSource.TARGET_DEPARTMENT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST)));
        register(definition("REGULARIZATION", "转正审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST)));
        register(definition("TRANSFER", "调岗审批", true,
                node("CURRENT_MANAGER", "原部门主管审批", ApproverSource.CURRENT_DEPARTMENT_MANAGER),
                node("TARGET_MANAGER", "新部门主管审批", ApproverSource.TARGET_DEPARTMENT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST),
                node("CEO_REVIEW", "CEO终审", ApproverSource.CEO)));
        register(definition("RESIGNATION", "离职审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST),
                node("CEO_REVIEW", "CEO终审", ApproverSource.CEO)));
        register(definition("PAYROLL_BATCH", "薪资批次审批", true,
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST),
                node("CEO_REVIEW", "CEO终审", ApproverSource.CEO)));
    }

    public ProcessDefinition require(String processType) {
        ProcessDefinition definition = definitions.get(processType);
        if (definition == null) {
            throw new BusinessException(ProcessErrorCode.PROCESS_TYPE_UNSUPPORTED,
                    "当前流程类型尚未开放", HttpStatus.BAD_REQUEST);
        }
        return definition;
    }

    public ProcessDefinition require(String processType, ProcessRoutingContext routingContext) {
        ProcessDefinition base = require(processType);
        if ("LEAVE_APPROVAL".equals(processType)) {
            if (routingContext == null || routingContext.leaveDurationDays() == null
                    || routingContext.leaveDurationDays().signum() <= 0) {
                throw new BusinessException(ProcessErrorCode.PROCESS_TYPE_UNSUPPORTED,
                        "请假审批必须提供大于0的请假天数", HttpStatus.BAD_REQUEST);
            }
            if (routingContext.leaveDurationDays().compareTo(java.math.BigDecimal.valueOf(15)) > 0) {
                return definition(base.processType(), base.displayName(), base.businessCallbackRequired(),
                        node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER),
                        node("CEO_REVIEW", "CEO终审", ApproverSource.CEO));
            }
        }
        if ("REGULAR_APPROVAL".equals(processType)
                && Boolean.TRUE.equals(routingContext == null ? null : routingContext.majorDecision())) {
            return appendCeo(base);
        }
        if ("TRANSFER_APPROVAL".equals(processType)
                && Boolean.TRUE.equals(routingContext == null ? null : routingContext.requiresCeoReview())) {
            return appendCeo(base);
        }
        return base;
    }

    public List<ProcessDefinition> all() {
        return List.copyOf(publishedDefinitions.values());
    }

    public ProcessDefinition restore(String processType, String routeNodeKeys) {
        if (routeNodeKeys == null || routeNodeKeys.isBlank()) {
            throw unavailable("审批路由快照缺失");
        }
        ProcessDefinition base = require(processType);
        String baseKeys = keys(base);
        if (baseKeys.equals(routeNodeKeys)) return base;
        ProcessDefinition withCeo = appendCeo(base);
        if (!base.nodes().stream().anyMatch(node -> "CEO_REVIEW".equals(node.key()))
                && keys(withCeo).equals(routeNodeKeys)) {
            return withCeo;
        }
        throw unavailable("审批路由快照与流程定义不匹配");
    }

    private void registerPublished(ProcessDefinition definition) {
        register(definition);
        publishedDefinitions.put(definition.processType(), definition);
    }

    private void register(ProcessDefinition definition) {
        definitions.put(definition.processType(), definition);
    }

    private ProcessDefinition definition(String type, String name, boolean callback,
                                         ApprovalNodeDefinition... nodes) {
        return new ProcessDefinition(type, name, List.of(nodes), callback);
    }

    private ApprovalNodeDefinition node(String key, String name, ApproverSource source) {
        return new ApprovalNodeDefinition(key, name, source);
    }

    private ProcessDefinition appendCeo(ProcessDefinition base) {
        List<ApprovalNodeDefinition> nodes = new java.util.ArrayList<>(base.nodes());
        nodes.add(node("CEO_REVIEW", "CEO终审", ApproverSource.CEO));
        return new ProcessDefinition(base.processType(), base.displayName(), nodes, base.businessCallbackRequired());
    }

    private String keys(ProcessDefinition definition) {
        return definition.nodes().stream().map(ApprovalNodeDefinition::key)
                .collect(Collectors.joining(","));
    }

    private BusinessException unavailable(String message) {
        return new BusinessException(ProcessErrorCode.PROCESS_TYPE_UNAVAILABLE, message, HttpStatus.CONFLICT);
    }
}
